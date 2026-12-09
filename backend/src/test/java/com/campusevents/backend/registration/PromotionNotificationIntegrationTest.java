package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.EventService;
import com.campusevents.backend.event.EventManagementService;
import com.campusevents.backend.notification.NotificationOutbox;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("b17-db")
@EnabledIfEnvironmentVariable(named = "B17_POSTGRES_TESTS", matches = "true")
class PromotionNotificationIntegrationTest {
    @Autowired UserRepository users;
    @Autowired EventService events;
    @Autowired RegistrationRepository registrations;
    @Autowired RegistrationService service;
    @Autowired RegistrationTransactions transactions;
    @Autowired NotificationOutbox outbox;
    @Autowired EventManagementService cancellations;
    @Autowired JwtService jwt;
    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @Test
    void commitsPromotionOutboxAndNotificationVisibleOnlyToRecipient() throws Exception {
        Fixture fixture = fixture();
        service.cancel(fixture.confirmed().id(), fixture.confirmed().studentId(), RegistrationStatus.CONFIRMED);
        service.cancel(fixture.confirmed().id(), fixture.confirmed().studentId(), RegistrationStatus.CONFIRMED);

        assertThat(state(fixture.confirmed())).isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(state(fixture.waiting())).isEqualTo(RegistrationStatus.CONFIRMED);
        mvc.perform(get("/api/student/notifications").header("Authorization", bearer(fixture.recipient())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("WAITLIST_PROMOTION"));
        mvc.perform(get("/api/student/notifications").header("Authorization", bearer(fixture.other())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/student/notifications")).andExpect(status().isUnauthorized());

        outbox.deliver();
        assertThat(jdbc.sql("""
                SELECT o.delivered_at IS NOT NULL FROM notification_outbox o
                JOIN notifications n ON n.id = o.notification_id WHERE n.recipient_id = :studentId
                """).param("studentId", fixture.recipient().getId()).query(Boolean.class).single()).isTrue();
    }

    @Test
    void rollBackRemovesNotificationAndRestoresBothRegistrations() {
        Fixture fixture = fixture();
        assertThatThrownBy(() -> transactions.forEvent(fixture.confirmed().eventId(), () -> {
            service.cancel(fixture.confirmed().id(), fixture.confirmed().studentId(), RegistrationStatus.CONFIRMED);
            throw new IllegalStateException("Force rollback");
        })).isInstanceOf(IllegalStateException.class).hasMessage("Force rollback");

        assertThat(state(fixture.confirmed())).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(state(fixture.waiting())).isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(jdbc.sql("SELECT count(*) FROM notifications WHERE recipient_id = :id")
                .param("id", fixture.recipient().getId()).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("""
                SELECT count(*) FROM notification_outbox o JOIN notifications n ON n.id = o.notification_id
                WHERE n.recipient_id = :id
                """).param("id", fixture.recipient().getId()).query(Long.class).single()).isZero();
    }

    @Test
    void onlyOwnerCanCancelRegistrationAndStudentsReceiveTheAppropriateNotification() throws Exception {
        Fixture fixture = fixture();
        long eventId = fixture.confirmed().eventId();
        long id = fixture.confirmed().id();
        String endpoint = "/api/organizer/events/{eventId}/registrations/{id}";
        mvc.perform(delete(endpoint, eventId, id).header("Authorization", bearer(user(Role.ORGANIZER))))
                .andExpect(status().isForbidden());
        mvc.perform(delete(endpoint, eventId, id).header("Authorization", bearer(fixture.other())))
                .andExpect(status().isForbidden());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(delete(endpoint, eventId, id).header("Authorization", bearer(fixture.organizer())))
                    .andExpect(status().isNoContent());
        }
        assertThat(state(fixture.confirmed())).isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(state(fixture.waiting())).isEqualTo(RegistrationStatus.CONFIRMED);
        assertNotification(fixture.other(), "ORGANIZER_CANCELLATION");
        assertNotification(fixture.recipient(), "WAITLIST_PROMOTION");
    }

    @Test
    void cancellingEventNotifiesEachAffectedStudentAndDoesNotPromote() throws Exception {
        Fixture fixture = fixture();
        long eventId = fixture.confirmed().eventId();
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/api/organizer/events/{id}/cancel", eventId)
                            .header("Authorization", bearer(fixture.organizer())))
                    .andExpect(status().isOk());
        }
        assertThat(events.findById(eventId).status().name()).isEqualTo("CANCELLED");
        assertThat(registrations.findByEventId(eventId)).allMatch(r -> r.status() == RegistrationStatus.CANCELLED);
        assertNotification(fixture.other(), "EVENT_CANCELLED");
        assertNotification(fixture.recipient(), "EVENT_CANCELLED");
    }

    @Test
    void rollingBackEventCancellationRestoresTheEventAndDoesNotNotify() throws Exception {
        Fixture fixture = fixture();
        long eventId = fixture.confirmed().eventId();
        assertThatThrownBy(() -> transactions.forEvent(eventId, () -> {
            cancellations.cancelEvent(eventId, fixture.organizer().getId());
            throw new IllegalStateException("Force rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(events.findById(eventId).status().name()).isEqualTo("PUBLISHED");
        assertThat(state(fixture.confirmed())).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(state(fixture.waiting())).isEqualTo(RegistrationStatus.WAITLISTED);
        mvc.perform(get("/api/student/notifications").header("Authorization", bearer(fixture.recipient())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    private void assertNotification(User recipient, String type) throws Exception {
        mvc.perform(get("/api/student/notifications").header("Authorization", bearer(recipient)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(type));
    }

    private Fixture fixture() {
        User organizer = user(Role.ORGANIZER);
        User other = user(Role.STUDENT);
        User recipient = user(Role.STUDENT);
        Instant now = Instant.now();
        var event = events.createEvent(organizer.getId(), "B17 fixture", null, 2,
                now.minusSeconds(60), now.plusSeconds(3600), now.plusSeconds(14400),
                now.plusSeconds(18000), now.plusSeconds(3600));
        events.publishEvent(event.getId(), organizer.getId(), now);
        var confirmed = registrations.save(Registration.newRegistration(event.getId(),
                other.getId(), RegistrationStatus.CONFIRMED, now));
        registrations.save(Registration.newRegistration(event.getId(),
                user(Role.STUDENT).getId(), RegistrationStatus.CONFIRMED, now));
        var waiting = registrations.save(Registration.newRegistration(event.getId(),
                recipient.getId(), RegistrationStatus.WAITLISTED, now));
        return new Fixture(organizer, other, recipient, confirmed, waiting);
    }

    private User user(Role role) {
        return users.save(new User(null, UUID.randomUUID() + "@example.edu", "not-used", "B17 Test", role, true));
    }

    private String bearer(User user) {
        return "Bearer " + jwt.generateToken(user.getEmail(), user.getRole());
    }

    private RegistrationStatus state(Registration registration) {
        return registrations.findById(registration.id()).orElseThrow().status();
    }

    private record Fixture(User organizer, User other, User recipient, Registration confirmed, Registration waiting) {
    }
}
