
package com.campusevents.backend.event;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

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
class EventManagementControllerTest {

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
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    private User organizer;

    private String organizerToken;
    private String otherOrganizerToken;
    private String studentToken;

    private Event event;

    @BeforeEach
    void setUp() {

        organizer = createUser(
                "management-organizer@mcbu.edu.tr",
                Role.ORGANIZER
        );

        User otherOrganizer = createUser(
                "management-other@mcbu.edu.tr",
                Role.ORGANIZER
        );

        User student = createUser(
                "management-student@mcbu.edu.tr",
                Role.STUDENT
        );

        organizerToken = tokenFor(organizer);

        otherOrganizerToken = tokenFor(otherOrganizer);

        studentToken = tokenFor(student);

        event = createPublishedEvent(50);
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

    private Event createPublishedEvent(int capacity) {

        Instant now = Instant.now();

        Event created = eventService.createEvent(
                organizer.getId(),
                "Event Management Workshop",
                "Event management API integration test",
                capacity,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.plusSeconds(3600)
        );

        return eventService.publishEvent(
                created.getId(),
                organizer.getId(),
                now
        );
    }

    private Registration register(
            long studentId,
            RegistrationStatus status) {

        return registrationRepository.save(
                Registration.newRegistration(
                        event.getId(),
                        studentId,
                        status,
                        Instant.now()
                )
        );
    }

    private void createConfirmedRegistrations(
            int count) {

        for (int i = 1; i <= count; i++) {

            User student = createUser(
                    "capacity-student-" + i
                            + "@mcbu.edu.tr",
                    Role.STUDENT
            );

            register(
                    student.getId(),
                    RegistrationStatus.CONFIRMED
            );
        }
    }

    private String cancelUrl() {

        return BASE_URL + "/" + event.getId()
                + "/cancel";
    }

    private String capacityUrl() {

        return BASE_URL + "/" + event.getId()
                + "/capacity";
    }

    private Event storedEvent() {

        return eventRepository
                .findById(event.getId())
                .orElseThrow();
    }

    @Test
    void shouldCancelEventAndActiveRegistrations()
            throws Exception {

        User firstStudent = createUser(
                "cancel-first@mcbu.edu.tr",
                Role.STUDENT
        );

        User secondStudent = createUser(
                "cancel-second@mcbu.edu.tr",
                Role.STUDENT
        );

        Registration confirmed = register(
                firstStudent.getId(),
                RegistrationStatus.CONFIRMED
        );

        Registration waitlisted = register(
                secondStudent.getId(),
                RegistrationStatus.WAITLISTED
        );

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.status")
                                .value("CANCELLED")
                )
                .andExpect(
                        jsonPath("$.cancelledRegistrations")
                                .value(2)
                )
                .andExpect(
                        jsonPath("$.changed")
                                .value(true)
                );

        assertEquals(
                EventStatus.CANCELLED,
                storedEvent().getStatus()
        );

        assertEquals(
                RegistrationStatus.CANCELLED,
                registrationRepository
                        .findById(confirmed.id())
                        .orElseThrow()
                        .status()
        );

        assertEquals(
                RegistrationStatus.CANCELLED,
                registrationRepository
                        .findById(waitlisted.id())
                        .orElseThrow()
                        .status()
        );
    }

    @Test
    void shouldHandleRepeatedCancellation()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.changed").value(true)
                );

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.changed").value(false)
                )
                .andExpect(
                        jsonPath("$.cancelledRegistrations")
                                .value(0)
                );
    }

    @Test
    void shouldExcludeCancelledEventFromStudentApi()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/api/student/events")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.length()").value(0)
                );
    }

    @Test
    void shouldIncreaseCapacityThroughRestApi()
            throws Exception {

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 100
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.capacity")
                                .value(100)
                )
                .andExpect(
                        jsonPath("$.remainingSeats")
                                .value(100)
                )
                .andExpect(
                        jsonPath("$.changed")
                                .value(true)
                );

        assertEquals(
                100,
                storedEvent().getCapacity()
        );
    }

    @Test
    void shouldReturn422WhenCapacityIsBelowConfirmedCount()
            throws Exception {

        createConfirmedRegistrations(40);

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 39
                                        }
                                        """)
                )
                .andExpect(status().is(422))
                .andExpect(
                        jsonPath("$.error")
                                .value("CAPACITY_BELOW_CONFIRMED")
                )
                .andExpect(
                        jsonPath("$.requestedCapacity")
                                .value(39)
                )
                .andExpect(
                        jsonPath("$.occupiedCount")
                                .value(40)
                );

        assertEquals(
                50,
                storedEvent().getCapacity()
        );

        assertEquals(
                40,
                registrationRepository
                        .findByEventId(event.getId())
                        .stream()
                        .filter(r ->
                                r.status()
                                        == RegistrationStatus.CONFIRMED)
                        .count()
        );
    }

    @Test
    void shouldAllowCapacityEqualToConfirmedCount()
            throws Exception {

        createConfirmedRegistrations(40);

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 40
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.capacity")
                                .value(40)
                )
                .andExpect(
                        jsonPath("$.remainingSeats")
                                .value(0)
                );

        assertEquals(
                40,
                storedEvent().getCapacity()
        );

        mockMvc.perform(
                        get("/api/student/events")
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[0].capacity")
                                .value(40)
                )
                .andExpect(
                        jsonPath("$[0].remainingSeats")
                                .value(0)
                )
                .andExpect(
                        jsonPath("$[0].full")
                                .value(true)
                );
    }

    @Test
    void shouldRejectInvalidCapacityBoundaries()
            throws Exception {

        for (int capacity : new int[]{0, 5001}) {

            mockMvc.perform(
                            patch(capacityUrl())
                                    .header(
                                            "Authorization",
                                            "Bearer " + organizerToken
                                    )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            "{\"capacity\":"
                                                    + capacity + "}"
                                    )
                    )
                    .andExpect(status().isBadRequest());
        }

        assertEquals(
                50,
                storedEvent().getCapacity()
        );
    }

    @Test
    void shouldRejectMissingCapacity()
            throws Exception {

        mockMvc.perform(
                        patch(capacityUrl())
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

        assertEquals(
                50,
                storedEvent().getCapacity()
        );
    }

    @Test
    void shouldRejectAnotherOrganizer()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + otherOrganizerToken
                                )
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + otherOrganizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 100
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());

        assertEquals(
                EventStatus.PUBLISHED,
                storedEvent().getStatus()
        );

        assertEquals(
                50,
                storedEvent().getCapacity()
        );
    }

    @Test
    void shouldRejectStudentAccess()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                )
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + studentToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 100
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnauthenticatedRequests()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                )
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        patch(capacityUrl())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 100
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectCapacityChangeForCancelledEvent()
            throws Exception {

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        patch(capacityUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "capacity": 100
                                        }
                                        """)
                )
                .andExpect(status().isConflict());

        assertEquals(
                50,
                storedEvent().getCapacity()
        );
    }

    @Test
    void shouldRejectCancellationOfCompletedEvent()
            throws Exception {

        eventService.closeExpiredRegistrations(
                event.getEndsAt()
        );

        mockMvc.perform(
                        post(cancelUrl())
                                .header(
                                        "Authorization",
                                        "Bearer " + organizerToken
                                )
                )
                .andExpect(status().isConflict());

        assertEquals(
                EventStatus.COMPLETED,
                storedEvent().getStatus()
        );
    }
}
