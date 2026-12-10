package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RegistrationCancellationIntegrationTest {

        @Autowired private MockMvc mockMvc;
        @Autowired private JwtService jwtService;
        @Autowired private UserRepository userRepository;
        @Autowired private EventService eventService;
        @Autowired private RegistrationRepository registrations;

        private User organizer;
        private User otherOrganizer;
        private User student1;
        private User student2;
        private String organizerToken;
        private String otherOrganizerToken;
        private String student1Token;
        private String student2Token;

        @BeforeEach
        void setUp() {
                organizer = userRepository.save(new User(null, "org1@mcbu.edu.tr", "hash", "Org 1", Role.ORGANIZER, true));
                otherOrganizer = userRepository.save(new User(null, "org2@mcbu.edu.tr", "hash", "Org 2", Role.ORGANIZER, true));
                student1 = userRepository.save(new User(null, "s1@mcbu.edu.tr", "hash", "Student 1", Role.STUDENT, true));
                student2 = userRepository.save(new User(null, "s2@mcbu.edu.tr", "hash", "Student 2", Role.STUDENT, true));

                organizerToken = jwtService.generateToken(organizer.getEmail(), Role.ORGANIZER);
                otherOrganizerToken = jwtService.generateToken(otherOrganizer.getEmail(), Role.ORGANIZER);
                student1Token = jwtService.generateToken(student1.getEmail(), Role.STUDENT);
                student2Token = jwtService.generateToken(student2.getEmail(), Role.STUDENT);
        }

        @Test
        void studentCancelsConfirmedRegistrationAndPromotesWaitlist() throws Exception {
                Instant now = Instant.now();
                Event event = publishedEvent(organizer.getId(), 1, now.plusSeconds(3600), now.plusSeconds(14400));
                Registration confirmed = registrations.save(
                                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.CONFIRMED, now.minusSeconds(20)));
                Registration waiting = registrations.save(
                                Registration.newRegistration(event.getId(), student2.getId(), RegistrationStatus.WAITLISTED, now.minusSeconds(10)));

                mockMvc.perform(delete("/api/student/registrations/{id}", confirmed.id())
                                                .header("Authorization", "Bearer " + student1Token))
                                .andExpect(status().isNoContent());

                assertThat(registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
                assertThat(registrations.findById(waiting.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CONFIRMED);
        }

        @Test
        void studentCancellationAfterDeadlineReturns422WithErrorCode() throws Exception {
                Instant now = Instant.now();
                Event event = publishedEvent(organizer.getId(), 2, now.minusSeconds(60), now.plusSeconds(14400));
                Registration confirmed = registrations.save(
                                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.CONFIRMED, now.minusSeconds(120)));

                mockMvc.perform(delete("/api/student/registrations/{id}", confirmed.id())
                                                .header("Authorization", "Bearer " + student1Token))
                                .andExpect(status().isUnprocessableContent())
                                .andExpect(jsonPath("$.code").value("CANCELLATION_DEADLINE_PASSED"));
        }

        @Test
        void studentCanLeaveWaitlistAfterStudentDeadlineBeforeStartAndPositionsRecalculate() throws Exception {
                Instant now = Instant.now();
                Event event = publishedEvent(organizer.getId(), 1, now.minusSeconds(60), now.plusSeconds(14400));
                Registration firstWait = registrations.save(
                                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.WAITLISTED, now.minusSeconds(20)));
                registrations.save(
                                Registration.newRegistration(event.getId(), student2.getId(), RegistrationStatus.WAITLISTED, now.minusSeconds(10)));

                mockMvc.perform(delete("/api/student/registrations/{id}/waitlist", firstWait.id())
                                                .header("Authorization", "Bearer " + student1Token))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/student/registrations")
                                                .header("Authorization", "Bearer " + student2Token))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].status").value("WAITLISTED"))
                                .andExpect(jsonPath("$[0].waitlistPosition").value(1));
        }

        @Test
        void studentCannotCancelAnotherStudentsRegistrationAndUnauthenticatedIsRejected() throws Exception {
                Instant now = Instant.now();
                Event event = publishedEvent(organizer.getId(), 2, now.plusSeconds(3600), now.plusSeconds(14400));
                Registration s1Reg = registrations.save(
                                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.CONFIRMED, now.minusSeconds(10)));

                mockMvc.perform(delete("/api/student/registrations/{id}", s1Reg.id()))
                                .andExpect(status().isUnauthorized());

                mockMvc.perform(delete("/api/student/registrations/{id}", s1Reg.id())
                                                .header("Authorization", "Bearer " + student2Token))
                                .andExpect(status().isNotFound());
        }

        @Test
        void organizerCancelsAfterStudentDeadlineAndOtherOrganizerIsForbidden() throws Exception {
                Instant now = Instant.now();
                Event event = publishedEvent(organizer.getId(), 1, now.minusSeconds(60), now.plusSeconds(14400));
                Registration confirmed = registrations.save(
                                Registration.newRegistration(event.getId(), student1.getId(), RegistrationStatus.CONFIRMED, now.minusSeconds(120)));

                mockMvc.perform(delete("/api/organizer/events/{eventId}/registrations/{id}", event.getId(), confirmed.id())
                                                .header("Authorization", "Bearer " + otherOrganizerToken))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/api/organizer/events/{eventId}/registrations/{id}", event.getId(), confirmed.id())
                                                .header("Authorization", "Bearer " + student1Token))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/api/organizer/events/{eventId}/registrations/{id}", event.getId(), confirmed.id())
                                                .header("Authorization", "Bearer " + organizerToken))
                                .andExpect(status().isNoContent());

                assertThat(registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
        }

        private Event publishedEvent(Long ownerId, int capacity, Instant cancellationDeadline, Instant startsAt) {
                Instant now = Instant.now();
                Event event = eventService.createEvent(
                                ownerId,
                                "Robotics Workshop",
                                "Campus event",
                                capacity,
                                now.minusSeconds(3600),
                                now.plusSeconds(3600),
                                startsAt,
                                startsAt.plusSeconds(3600),
                                cancellationDeadline);
                return eventService.publishEvent(event.getId(), ownerId, now);
        }
}