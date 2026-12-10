
package com.campusevents.backend.attendance;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD
)
class AttendanceControllerTest {

    private static final String BASE_URL =
            "/api/organizer/events";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private RegistrationRepository registrationRepository;

    private User organizer;
    private User student;

    private String organizerToken;
    private String otherOrganizerToken;
    private String studentToken;

    private Event event;
    private Registration registration;

    @BeforeEach
    void setUp() {

        organizer = createUser(
                "attendance-organizer@mcbu.edu.tr",
                Role.ORGANIZER
        );

        User otherOrganizer = createUser(
                "attendance-other@mcbu.edu.tr",
                Role.ORGANIZER
        );

        student = createUser(
                "attendance-student@mcbu.edu.tr",
                Role.STUDENT
        );

        organizerToken = tokenFor(organizer);

        otherOrganizerToken = tokenFor(otherOrganizer);

        studentToken = tokenFor(student);

        event = createPublishedEvent(600);

        registration = registrationRepository.save(
                Registration.newRegistration(
                        event.getId(),
                        student.getId(),
                        RegistrationStatus.CONFIRMED,
                        Instant.now()
                )
        );
    }

    private User createUser(
            String email,
            Role role) {

        return userRepository.save(
                new User(
                        null,
                        email,
                        "test-password-hash",
                        "Integration Test User",
                        role,
                        true
                )
        );
    }

    private String tokenFor(User user) {

        return jwtService.generateToken(
                user.getEmail(),
                user.getRole()
        );
    }

    private Event createPublishedEvent(
            long secondsUntilStart) {

        Instant now = Instant.now();

        Event created = eventService.createEvent(
                organizer.getId(),
                "Attendance Workshop",
                "Attendance API integration test",
                50,
                now.minusSeconds(3600),
                now.plusSeconds(300),
                now.plusSeconds(secondsUntilStart),
                now.plusSeconds(secondsUntilStart + 7200),
                now.plusSeconds(300)
        );

        return eventService.publishEvent(
                created.getId(),
                organizer.getId(),
                now
        );
    }

    private String participantsUrl(long eventId) {

        return BASE_URL + "/" + eventId + "/participants";
    }

    private String attendanceUrl(
            long eventId,
            long registrationId) {

        return participantsUrl(eventId)
                + "/" + registrationId
                + "/attendance";
    }

    private Registration storedRegistration() {

        return registrationRepository
                .findById(registration.id())
                .orElseThrow();
    }

    @Test
    void shouldReturnOrganizerParticipantList()
            throws Exception {

        mockMvc.perform(
                        get(participantsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(
                        jsonPath("$[0].registrationId")
                                .value(registration.id())
                )
                .andExpect(
                        jsonPath("$[0].studentId")
                                .value(student.getId())
                )
                .andExpect(
                        jsonPath("$[0].status")
                                .value("CONFIRMED")
                )
                .andExpect(
                        jsonPath("$[0].attendanceEditable")
                                .value(true)
                );
    }

    @Test
    void shouldMarkAttendanceThroughRestApi()
            throws Exception {

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "ATTENDED"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.registrationId")
                                .value(registration.id())
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("ATTENDED")
                )
                .andExpect(
                        jsonPath("$.attendanceEditable")
                                .value(true)
                );

        assertEquals(
                RegistrationStatus.ATTENDED,
                storedRegistration().status()
        );
    }

    @Test
    void shouldCorrectAttendanceThroughRestApi()
            throws Exception {

        registrationRepository.save(
                registration.withStatus(
                        RegistrationStatus.ATTENDED
                )
        );

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "NO_SHOW"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.status")
                                .value("NO_SHOW")
                );

        assertEquals(
                RegistrationStatus.NO_SHOW,
                storedRegistration().status()
        );

        assertEquals(
                1,
                registrationRepository
                        .findByEventId(event.getId())
                        .size()
        );
    }

    @Test
    void shouldRejectUnauthenticatedRequests()
            throws Exception {

        mockMvc.perform(
                        get(participantsUrl(event.getId()))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectStudentAccess()
            throws Exception {

        mockMvc.perform(
                        get(participantsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "ATTENDED"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        assertEquals(
                RegistrationStatus.CONFIRMED,
                storedRegistration().status()
        );
    }

    @Test
    void shouldRejectAnotherOrganizer()
            throws Exception {

        mockMvc.perform(
                        get(participantsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        "Bearer " + otherOrganizerToken
                                )
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + otherOrganizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "ATTENDED"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        assertEquals(
                RegistrationStatus.CONFIRMED,
                storedRegistration().status()
        );
    }

    @Test
    void shouldRejectInvalidAttendanceStatus()
            throws Exception {

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "CANCELLED"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        assertEquals(
                RegistrationStatus.CONFIRMED,
                storedRegistration().status()
        );
    }

    @Test
    void shouldRejectMissingAttendanceStatus()
            throws Exception {

        mockMvc.perform(
                        patch(attendanceUrl(
                                event.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("{}")
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectAttendanceOutsideTimeWindow()
            throws Exception {

        Event futureEvent =
                createPublishedEvent(7200);

        Registration futureRegistration =
                registrationRepository.save(
                        Registration.newRegistration(
                                futureEvent.getId(),
                                student.getId(),
                                RegistrationStatus.CONFIRMED,
                                Instant.now()
                        )
                );

        mockMvc.perform(
                        patch(attendanceUrl(
                                futureEvent.getId(),
                                futureRegistration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "ATTENDED"
                                        }
                                        """)
                )
                .andExpect(status().isConflict());

        assertEquals(
                RegistrationStatus.CONFIRMED,
                registrationRepository
                        .findById(futureRegistration.id())
                        .orElseThrow()
                        .status()
        );
    }

    @Test
    void shouldRejectRegistrationFromAnotherEvent()
            throws Exception {

        Event anotherEvent =
                createPublishedEvent(600);

        mockMvc.perform(
                        patch(attendanceUrl(
                                anotherEvent.getId(),
                                registration.id()
                        ))
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "status": "ATTENDED"
                                        }
                                        """)
                )
                .andExpect(status().isNotFound());

        assertEquals(
                RegistrationStatus.CONFIRMED,
                storedRegistration().status()
        );
    }
}
