package com.campusevents.backend.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.campusevents.backend.attendance.AttendanceAudit;
import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventRequest;
import com.campusevents.backend.event.EventService;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AuditLoggingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private EventService eventService;
    @Autowired private RegistrationRepository registrations;
    @Autowired private AttendanceAudit attendanceAudit;
    @Autowired private AuditLogRepository auditLogRepository;

    private User admin;
    private User organizer;
    private User otherOrganizer;
    private User student1;
    private User student2;
    private String adminToken;
    private String organizerToken;
    private String otherOrganizerToken;
    private String student1Token;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(new User(null, "admin@mcbu.edu.tr", "super-secret-hash", "Admin User", Role.ADMIN, true));
        organizer = userRepository.save(new User(null, "org@mcbu.edu.tr", "org-secret-hash", "Org User", Role.ORGANIZER, true));
        otherOrganizer = userRepository.save(new User(null, "org2@mcbu.edu.tr", "org2-secret-hash", "Other Org", Role.ORGANIZER, true));
        student1 = userRepository.save(new User(null, "s1@mcbu.edu.tr", "s1-secret-hash", "Student 1", Role.STUDENT, true));
        student2 = userRepository.save(new User(null, "s2@mcbu.edu.tr", "s2-secret-hash", "Student 2", Role.STUDENT, true));

        adminToken = jwtService.generateToken(admin.getEmail(), Role.ADMIN);
        organizerToken = jwtService.generateToken(organizer.getEmail(), Role.ORGANIZER);
        otherOrganizerToken = jwtService.generateToken(otherOrganizer.getEmail(), Role.ORGANIZER);
        student1Token = jwtService.generateToken(student1.getEmail(), Role.STUDENT);
    }

    @Test
    void recordsEventLifecycleCapacityCancellationAndHidesSensitiveData() throws Exception {
        Instant now = Instant.now();
        Event event = eventService.createEvent(
                organizer.getId(), "Robotics Day", "Desc", 5,
                now.minusSeconds(3600), now.plusSeconds(3600),
                now.plusSeconds(14400), now.plusSeconds(18000), now.plusSeconds(3600));

        eventService.updateEvent(event.getId(), organizer.getId(), new EventRequest(
                "Robotics Day v2", "Updated", 10,
                now.minusSeconds(3600), now.plusSeconds(3600),
                now.plusSeconds(14400), now.plusSeconds(18000), now.plusSeconds(3600)));

        eventService.publishEvent(event.getId(), organizer.getId(), now);

        mockMvc.perform(patch("/api/organizer/events/{id}/capacity", event.getId())
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"capacity\": 15}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/organizer/events/{id}/cancel", event.getId())
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/admin/audit-logs")
                        .param("entityType", "EVENT")
                        .param("entityId", event.getId().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("EVENT_CREATED", "EVENT_UPDATED", "EVENT_PUBLISHED", "EVENT_CAPACITY_CHANGED", "EVENT_CANCELLED");
        assertThat(body).doesNotContain("super-secret-hash", "org-secret-hash", adminToken, organizerToken);
    }

    @Test
    void recordsRegistrationCancellationPromotionAndAttendanceCorrections() throws Exception {
        Instant now = Instant.now();
        Event event = eventService.createEvent(
                organizer.getId(), "AI Talk", "Desc", 1,
                now.minusSeconds(3600), now.plusSeconds(3600),
                now.plusSeconds(14400), now.plusSeconds(18000), now.plusSeconds(3600));
        eventService.publishEvent(event.getId(), organizer.getId(), now);

        Registration confirmed = registrations.save(
                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.CONFIRMED, now.minusSeconds(20)));
        Registration waitlisted = registrations.save(
                Registration.newRegistration(event.getId(), student2.getId(), RegistrationStatus.WAITLISTED, now.minusSeconds(10)));

        mockMvc.perform(delete("/api/student/registrations/{id}", confirmed.id())
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isNoContent());

        attendanceAudit.record(organizer.getId(), waitlisted.id(),
                RegistrationStatus.ATTENDED, RegistrationStatus.NO_SHOW, now);

        var cancelledLogs = auditLogRepository.findByEntity("REGISTRATION", confirmed.id());
        assertThat(cancelledLogs).anySatisfy(log -> {
            assertThat(log.id()).isNotNull();
            assertThat(log.actorId()).isEqualTo(student1.getId());
            assertThat(log.actionType()).isEqualTo("REGISTRATION_CANCELLED");
            assertThat(log.oldState()).isEqualTo("CONFIRMED");
            assertThat(log.newState()).isEqualTo("CANCELLED");
            assertThat(log.timestamp()).isNotNull();
        });

        var promotedAndAttendanceLogs = auditLogRepository.findByEntity("REGISTRATION", waitlisted.id());
        assertThat(promotedAndAttendanceLogs).anySatisfy(log -> {
            assertThat(log.actionType()).isEqualTo("WAITLIST_PROMOTED");
            assertThat(log.oldState()).isEqualTo("WAITLISTED");
            assertThat(log.newState()).isEqualTo("CONFIRMED");
        });
        assertThat(promotedAndAttendanceLogs).anySatisfy(log -> {
            assertThat(log.actorId()).isEqualTo(organizer.getId());
            assertThat(log.actionType()).isEqualTo("ATTENDANCE_UPDATED");
            assertThat(log.oldState()).isEqualTo("ATTENDED");
            assertThat(log.newState()).isEqualTo("NO_SHOW");
        });
    }

    @Test
    void failedOperationsDoNotCreateMisleadingAuditRecords() throws Exception {
        Instant now = Instant.now();
        Event event = eventService.createEvent(
                organizer.getId(), "Security Seminar", "Desc", 2,
                now.minusSeconds(3600), now.plusSeconds(3600),
                now.plusSeconds(14400), now.plusSeconds(18000), now.plusSeconds(3600));
        eventService.publishEvent(event.getId(), organizer.getId(), now);

        int countBefore = auditLogRepository.findAll().size();

        mockMvc.perform(post("/api/organizer/events/{id}/cancel", event.getId())
                        .header("Authorization", "Bearer " + otherOrganizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/organizer/events/{id}/capacity", event.getId())
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"capacity\": 0}"))
                .andExpect(status().isBadRequest());

        assertThat(auditLogRepository.findAll()).hasSize(countBefore);
    }

    @Test
    void restrictsAuditEndpointToAdminsOnly() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}