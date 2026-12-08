
package com.campusevents.backend.event;

import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventManagementServiceTest {

    private static final long ORGANIZER_ID = 10L;

    private static final Instant NOW =
            Instant.parse("2026-12-16T10:00:00Z");

    private InMemoryEventRepository events;
    private InMemoryRegistrationRepository registrations;
    private EventService eventService;
    private EventManagementService managementService;
    private EventManagementEffects effects;
    private Event event;

    @BeforeEach
    void setUp() {

        events = new InMemoryEventRepository();

        registrations =
                new InMemoryRegistrationRepository();

        eventService = new EventService(events);

        effects = mock(EventManagementEffects.class);

        managementService =
                new EventManagementService(
                        eventService,
                        events,
                        new EventCapacityService(registrations),
                        registrations,
                        effects,
                        Clock.fixed(NOW, ZoneOffset.UTC)
                );

        event = createEvent(50);

        eventService.publishEvent(
                event.getId(),
                ORGANIZER_ID,
                NOW
        );
    }

    private Event createEvent(int capacity) {

        return eventService.createEvent(
                ORGANIZER_ID,
                "Campus Workshop",
                "Event management tests",
                capacity,
                NOW.minusSeconds(3600),
                NOW.plusSeconds(3600),
                NOW.plusSeconds(7200),
                NOW.plusSeconds(10800),
                NOW.plusSeconds(3600)
        );
    }

    private Registration register(
            long studentId,
            RegistrationStatus status) {

        return registrations.save(
                Registration.newRegistration(
                        event.getId(),
                        studentId,
                        status,
                        NOW
                )
        );
    }

    private Registration stored(long registrationId) {

        return registrations.findById(registrationId)
                .orElseThrow();
    }

    private void assertRejected(
            HttpStatus status,
            Runnable operation) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        operation::run
                );

        assertEquals(
                status,
                exception.getStatusCode()
        );
    }

    @Test
    void shouldCancelPublishedEvent() {

        EventManagementResponse response =
                managementService.cancelEvent(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertEquals(
                EventStatus.CANCELLED,
                response.status()
        );

        assertTrue(response.changed());

        assertEquals(
                EventStatus.CANCELLED,
                events.findById(event.getId())
                        .orElseThrow()
                        .getStatus()
        );

        verify(effects).recordAudit(
                ORGANIZER_ID,
                "EVENT",
                event.getId(),
                "PUBLISHED",
                "CANCELLED",
                NOW
        );
    }

    @Test
    void shouldCancelAllActiveRegistrations() {

        Registration confirmed = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        Registration waitlisted = register(
                102L,
                RegistrationStatus.WAITLISTED
        );

        EventManagementResponse response =
                managementService.cancelEvent(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertEquals(
                RegistrationStatus.CANCELLED,
                stored(confirmed.id()).status()
        );

        assertEquals(
                RegistrationStatus.CANCELLED,
                stored(waitlisted.id()).status()
        );

        assertEquals(
                2,
                response.cancelledRegistrations()
        );

        verify(effects).recordAudit(
                ORGANIZER_ID,
                "REGISTRATION",
                confirmed.id(),
                "CONFIRMED",
                "CANCELLED",
                NOW
        );

        verify(effects).recordAudit(
                ORGANIZER_ID,
                "REGISTRATION",
                waitlisted.id(),
                "WAITLISTED",
                "CANCELLED",
                NOW
        );
    }

    @Test
    void shouldNotifyEveryAffectedStudent() {

        register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        register(
                102L,
                RegistrationStatus.WAITLISTED
        );

        managementService.cancelEvent(
                event.getId(),
                ORGANIZER_ID
        );

        verify(effects).notifyCancellation(
                101L,
                event.getId(),
                event.getTitle(),
                NOW
        );

        verify(effects).notifyCancellation(
                102L,
                event.getId(),
                event.getTitle(),
                NOW
        );
    }

    @Test
    void shouldPreserveInactiveRegistrationHistory() {

        Registration cancelled = register(
                101L,
                RegistrationStatus.CANCELLED
        );

        Registration attended = register(
                102L,
                RegistrationStatus.ATTENDED
        );

        Registration noShow = register(
                103L,
                RegistrationStatus.NO_SHOW
        );

        EventManagementResponse response =
                managementService.cancelEvent(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertEquals(
                RegistrationStatus.CANCELLED,
                stored(cancelled.id()).status()
        );

        assertEquals(
                RegistrationStatus.ATTENDED,
                stored(attended.id()).status()
        );

        assertEquals(
                RegistrationStatus.NO_SHOW,
                stored(noShow.id()).status()
        );

        assertEquals(
                0,
                response.cancelledRegistrations()
        );

        verify(effects, never())
                .notifyCancellation(
                        anyLong(),
                        anyLong(),
                        anyString(),
                        any(Instant.class)
                );
    }

    @Test
    void shouldNotDuplicateCancellationEffects() {

        register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        managementService.cancelEvent(
                event.getId(),
                ORGANIZER_ID
        );

        clearInvocations(effects);

        EventManagementResponse secondResponse =
                managementService.cancelEvent(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertFalse(secondResponse.changed());

        assertEquals(
                0,
                secondResponse.cancelledRegistrations()
        );

        verifyNoInteractions(effects);
    }

    @Test
    void shouldExcludeCancelledEventFromStudentListing() {

        managementService.cancelEvent(
                event.getId(),
                ORGANIZER_ID
        );

        assertTrue(
                eventService.getPublishedEvents(NOW)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectCancellationByAnotherOrganizer() {

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> managementService.cancelEvent(
                        event.getId(),
                        999L
                )
        );

        assertEquals(
                EventStatus.PUBLISHED,
                event.getStatus()
        );

        verifyNoInteractions(effects);
    }

    @Test
    void shouldRejectCancellationOfCompletedEvent() {

        eventService.closeExpiredRegistrations(
                event.getEndsAt()
        );

        assertRejected(
                HttpStatus.CONFLICT,
                () -> managementService.cancelEvent(
                        event.getId(),
                        ORGANIZER_ID
                )
        );

        assertEquals(
                EventStatus.COMPLETED,
                event.getStatus()
        );

        verifyNoInteractions(effects);
    }

    @Test
    void shouldRejectMissingEvent() {

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> managementService.cancelEvent(
                        99999L,
                        ORGANIZER_ID
                )
        );

        verifyNoInteractions(effects);
    }

    @Test
    void shouldIncreaseCapacity() {

        EventManagementResponse response =
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        100
                );

        assertEquals(100, response.capacity());

        assertEquals(
                100,
                response.remainingSeats()
        );

        assertTrue(response.changed());

        verify(effects).recordAudit(
                ORGANIZER_ID,
                "EVENT",
                event.getId(),
                "CAPACITY:50",
                "CAPACITY:100",
                NOW
        );
    }

    @Test
    void shouldRejectCapacityBelowConfirmedCount() {

        for (long studentId = 1;
                studentId <= 40;
                studentId++) {

            register(
                    studentId,
                    RegistrationStatus.CONFIRMED
            );
        }

        CapacityBelowConfirmedException exception =
                assertThrows(
                        CapacityBelowConfirmedException.class,
                        () -> managementService.changeCapacity(
                                event.getId(),
                                ORGANIZER_ID,
                                39
                        )
                );

        assertEquals(
                39,
                exception.getRequestedCapacity()
        );

        assertEquals(
                40L,
                exception.getOccupiedCount()
        );

        assertEquals(
                50,
                event.getCapacity()
        );

        verifyNoInteractions(effects);
    }

    @Test
    void shouldAllowCapacityEqualToConfirmedCount() {

        for (long studentId = 1;
                studentId <= 40;
                studentId++) {

            register(
                    studentId,
                    RegistrationStatus.CONFIRMED
            );
        }

        EventManagementResponse response =
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        40
                );

        assertEquals(40, response.capacity());

        assertEquals(0, response.remainingSeats());

        assertTrue(response.changed());
    }

    @Test
    void shouldExcludeWaitlistedStudentsFromOccupiedSeats() {

        register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        register(
                102L,
                RegistrationStatus.WAITLISTED
        );

        EventManagementResponse response =
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        1
                );

        assertEquals(1L, response.occupiedCount());
        assertEquals(1L, response.waitingCount());
        assertEquals(0, response.remainingSeats());
    }

    @Test
    void shouldProtectAttendanceRelatedOccupiedSeats() {

        register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        register(
                102L,
                RegistrationStatus.ATTENDED
        );

        register(
                103L,
                RegistrationStatus.NO_SHOW
        );

        assertThrows(
                CapacityBelowConfirmedException.class,
                () -> managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        2
                )
        );

        assertEquals(50, event.getCapacity());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldRejectInvalidCapacityBoundaries() {

        for (int capacity : new int[]{-1, 0, 5001}) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> managementService.changeCapacity(
                            event.getId(),
                            ORGANIZER_ID,
                            capacity
                    )
            );
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        null
                )
        );

        assertEquals(50, event.getCapacity());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldAcceptValidCapacityBoundaries() {

        assertEquals(
                1,
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        1
                ).capacity()
        );

        assertEquals(
                5000,
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        5000
                ).capacity()
        );
    }

    @Test
    void shouldRejectCapacityChangeByAnotherOrganizer() {

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> managementService.changeCapacity(
                        event.getId(),
                        999L,
                        100
                )
        );

        assertEquals(50, event.getCapacity());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldRejectCapacityChangeForCancelledEvent() {

        managementService.cancelEvent(
                event.getId(),
                ORGANIZER_ID
        );

        clearInvocations(effects);

        assertRejected(
                HttpStatus.CONFLICT,
                () -> managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        100
                )
        );

        assertEquals(50, event.getCapacity());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldRejectCapacityChangeForCompletedEvent() {

        eventService.closeExpiredRegistrations(
                event.getEndsAt()
        );

        assertRejected(
                HttpStatus.CONFLICT,
                () -> managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        100
                )
        );

        assertEquals(50, event.getCapacity());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldNotDuplicateUnchangedCapacityOperation() {

        EventManagementResponse response =
                managementService.changeCapacity(
                        event.getId(),
                        ORGANIZER_ID,
                        50
                );

        assertFalse(response.changed());

        verifyNoInteractions(effects);
    }

    @Test
    void shouldNotCancelRegistrationsOfOtherEvents() {

        Event anotherEvent = createEvent(100);

        Registration otherRegistration =
                registrations.save(
                        Registration.newRegistration(
                                anotherEvent.getId(),
                                101L,
                                RegistrationStatus.CONFIRMED,
                                NOW
                        )
                );

        managementService.cancelEvent(
                event.getId(),
                ORGANIZER_ID
        );

        assertEquals(
                RegistrationStatus.CONFIRMED,
                stored(otherRegistration.id()).status()
        );

        assertEquals(
                EventStatus.DRAFT,
                anotherEvent.getStatus()
        );
    }
}
