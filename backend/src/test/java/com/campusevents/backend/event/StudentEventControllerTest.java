

package com.campusevents.backend.event;

import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class StudentEventControllerTest {

    private static final Instant NOW =
            Instant.parse("2026-12-03T10:00:00Z");

    private EventService eventService;
    private InMemoryRegistrationRepository registrations;
    private StudentEventController controller;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        eventService = new EventService(
                new InMemoryEventRepository()
        );

        registrations = new InMemoryRegistrationRepository();

        EventCapacityService capacityService =
                new EventCapacityService(registrations);

        controller = new StudentEventController(
                eventService,
                capacityService,
                clock
        );
    }

    private Event createEvent(int capacity) {

        return eventService.createEvent(
                1L,
                "Robotics Workshop",
                "Campus event",
                capacity,
                NOW.minusSeconds(3600),
                NOW.plusSeconds(3600),
                NOW.plusSeconds(7200),
                NOW.plusSeconds(10800),
                NOW.plusSeconds(3600)
        );
    }

    private Event createPublishedEvent(int capacity) {

        Event event = createEvent(capacity);

        return eventService.publishEvent(
                event.getId(),
                1L,
                NOW
        );
    }

    private void addRegistration(
            Event event,
            long studentId,
            RegistrationStatus status) {

        registrations.save(
                Registration.newRegistration(
                        event.getId(),
                        studentId,
                        status,
                        NOW
                )
        );
    }

    @Test
    void shouldCalculateRemainingSeatsCorrectly() {

        Event event = createPublishedEvent(10);

        addRegistration(event, 1L, RegistrationStatus.CONFIRMED);
        addRegistration(event, 2L, RegistrationStatus.CONFIRMED);
        addRegistration(event, 3L, RegistrationStatus.WAITLISTED);
        addRegistration(event, 4L, RegistrationStatus.CANCELLED);

        StudentEventResponse response =
                controller.getPublishedEvents().getFirst();

        assertEquals(2L, response.registeredCount());
        assertEquals(8, response.remainingSeats());
        assertFalse(response.full());
    }

    @Test
    void shouldIdentifyFullEvents() {

        Event event = createPublishedEvent(2);

        addRegistration(event, 1L, RegistrationStatus.CONFIRMED);
        addRegistration(event, 2L, RegistrationStatus.CONFIRMED);

        StudentEventResponse response =
                controller.getPublishedEvents().getFirst();

        assertEquals(0, response.remainingSeats());
        assertTrue(response.full());
    }

    @Test
    void shouldExcludeDraftEvents() {

        createEvent(100);

        assertTrue(
                controller.getPublishedEvents().isEmpty()
        );
    }

    @Test
    void shouldCountAttendanceStatusesAsOccupiedSeats() {

        Event event = createPublishedEvent(5);

        addRegistration(event, 1L, RegistrationStatus.CONFIRMED);
        addRegistration(event, 2L, RegistrationStatus.ATTENDED);
        addRegistration(event, 3L, RegistrationStatus.NO_SHOW);
        addRegistration(event, 4L, RegistrationStatus.WAITLISTED);
        addRegistration(event, 5L, RegistrationStatus.CANCELLED);

        StudentEventResponse response =
                controller.getPublishedEvents().getFirst();

        assertEquals(3L, response.registeredCount());
        assertEquals(2, response.remainingSeats());
        assertFalse(response.full());
    }
}
