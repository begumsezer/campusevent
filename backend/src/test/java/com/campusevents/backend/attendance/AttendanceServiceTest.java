
package com.campusevents.backend.attendance;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;
import com.campusevents.backend.event.InMemoryEventRepository;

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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AttendanceServiceTest {

    private static final long ORGANIZER_ID = 10L;

    private static final Instant START =
            Instant.parse("2026-12-15T12:00:00Z");

    private static final Instant END =
            START.plusSeconds(7200);

    private static final Instant WINDOW_OPEN =
            START.minusSeconds(1800);

    private static final Instant WINDOW_CLOSE =
            END.plusSeconds(86400);

    private EventService eventService;
    private InMemoryRegistrationRepository registrations;
    private AttendanceAudit audit;
    private Event event;

    @BeforeEach
    void setUp() {

        eventService = new EventService(
                new InMemoryEventRepository()
        );

        registrations =
                spy(new InMemoryRegistrationRepository());

        audit = mock(AttendanceAudit.class);

        event = createEvent(true);
    }

    private Event createEvent(boolean publish) {

        Event created = eventService.createEvent(
                ORGANIZER_ID,
                "Campus Workshop",
                "Attendance test",
                100,
                START.minusSeconds(86400),
                START.minusSeconds(3600),
                START,
                END,
                START.minusSeconds(3600)
        );

        if (publish) {

            return eventService.publishEvent(
                    created.getId(),
                    ORGANIZER_ID,
                    START.minusSeconds(7200)
            );
        }

        return created;
    }

    private AttendanceService serviceAt(Instant now) {

        return new AttendanceService(
                eventService,
                registrations,
                audit,
                Clock.fixed(now, ZoneOffset.UTC)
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
                        START.minusSeconds(7200)
                )
        );
    }

    private Registration stored(long registrationId) {

        return registrations.findById(registrationId)
                .orElseThrow();
    }

    private AttendanceResponse mark(
            Registration registration,
            RegistrationStatus status,
            Instant now) {

        return serviceAt(now).markAttendance(
                event.getId(),
                ORGANIZER_ID,
                registration.id(),
                status
        );
    }

    private void assertRejected(
            HttpStatus expectedStatus,
            Runnable operation) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        operation::run
                );

        assertEquals(
                expectedStatus,
                exception.getStatusCode()
        );
    }

    @Test
    void shouldMarkConfirmedRegistrationAsAttended() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        AttendanceResponse result = mark(
                registration,
                RegistrationStatus.ATTENDED,
                START
        );

        assertEquals(
                RegistrationStatus.ATTENDED,
                result.status()
        );

        assertEquals(
                RegistrationStatus.ATTENDED,
                stored(registration.id()).status()
        );

        assertEquals(
                registration.id(),
                result.registrationId()
        );

        assertEquals(
                registration.joinedAt(),
                result.joinedAt()
        );

        verify(audit).record(
                ORGANIZER_ID,
                registration.id(),
                RegistrationStatus.CONFIRMED,
                RegistrationStatus.ATTENDED,
                START
        );
    }

    @Test
    void shouldMarkConfirmedRegistrationAsNoShow() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        mark(
                registration,
                RegistrationStatus.NO_SHOW,
                END
        );

        assertEquals(
                RegistrationStatus.NO_SHOW,
                stored(registration.id()).status()
        );
    }

    @Test
    void shouldRejectWaitlistedAndCancelledRegistrations() {

        for (RegistrationStatus status : List.of(
                RegistrationStatus.WAITLISTED,
                RegistrationStatus.CANCELLED)) {

            Registration registration = register(
                    101L,
                    status
            );

            assertRejected(
                    HttpStatus.CONFLICT,
                    () -> mark(
                            registration,
                            RegistrationStatus.ATTENDED,
                            START
                    )
            );

            assertEquals(
                    status,
                    stored(registration.id()).status()
            );
        }

        verifyNoInteractions(audit);
    }

    @Test
    void shouldRejectUnauthorizedOrganizer() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> serviceAt(START).markAttendance(
                        event.getId(),
                        999L,
                        registration.id(),
                        RegistrationStatus.ATTENDED
                )
        );

        assertEquals(
                RegistrationStatus.CONFIRMED,
                stored(registration.id()).status()
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldRejectRegistrationFromAnotherEvent() {

        Event anotherEvent = createEvent(true);

        Registration registration = registrations.save(
                Registration.newRegistration(
                        anotherEvent.getId(),
                        101L,
                        RegistrationStatus.CONFIRMED,
                        START.minusSeconds(7200)
                )
        );

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> mark(
                        registration,
                        RegistrationStatus.ATTENDED,
                        START
                )
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldRejectAttendanceBeforeOpeningBoundary() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        assertRejected(
                HttpStatus.CONFLICT,
                () -> mark(
                        registration,
                        RegistrationStatus.ATTENDED,
                        WINDOW_OPEN.minusNanos(1)
                )
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldAllowAttendanceAtOpeningBoundary() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        AttendanceResponse response = mark(
                registration,
                RegistrationStatus.ATTENDED,
                WINDOW_OPEN
        );

        assertEquals(
                RegistrationStatus.ATTENDED,
                response.status()
        );
    }

    @Test
    void shouldAllowCorrectionAtClosingBoundary() {

        Registration registration = register(
                101L,
                RegistrationStatus.ATTENDED
        );

        eventService.closeExpiredRegistrations(
                WINDOW_CLOSE
        );

        AttendanceResponse response = mark(
                registration,
                RegistrationStatus.NO_SHOW,
                WINDOW_CLOSE
        );

        assertEquals(
                RegistrationStatus.NO_SHOW,
                response.status()
        );

        verify(audit).record(
                ORGANIZER_ID,
                registration.id(),
                RegistrationStatus.ATTENDED,
                RegistrationStatus.NO_SHOW,
                WINDOW_CLOSE
        );
    }

    @Test
    void shouldRejectAttendanceAfterClosingBoundary() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        assertRejected(
                HttpStatus.CONFLICT,
                () -> mark(
                        registration,
                        RegistrationStatus.ATTENDED,
                        WINDOW_CLOSE.plusNanos(1)
                )
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldCorrectNoShowToAttended() {

        Registration registration = register(
                101L,
                RegistrationStatus.NO_SHOW
        );

        mark(
                registration,
                RegistrationStatus.ATTENDED,
                END
        );

        assertEquals(
                RegistrationStatus.ATTENDED,
                stored(registration.id()).status()
        );

        verify(audit).record(
                ORGANIZER_ID,
                registration.id(),
                RegistrationStatus.NO_SHOW,
                RegistrationStatus.ATTENDED,
                END
        );
    }

    @Test
    void shouldNotDuplicateAttendanceOperation() {

        Registration registration = register(
                101L,
                RegistrationStatus.ATTENDED
        );

        clearInvocations(registrations);

        AttendanceResponse response = mark(
                registration,
                RegistrationStatus.ATTENDED,
                START
        );

        assertEquals(
                registration.id(),
                response.registrationId()
        );

        verify(registrations, never())
                .save(any(Registration.class));

        verifyNoInteractions(audit);
    }

    @Test
    void shouldRejectInvalidTargetStatus() {

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        assertRejected(
                HttpStatus.BAD_REQUEST,
                () -> mark(
                        registration,
                        RegistrationStatus.CANCELLED,
                        START
                )
        );

        assertRejected(
                HttpStatus.BAD_REQUEST,
                () -> mark(
                        registration,
                        null,
                        START
                )
        );

        assertEquals(
                RegistrationStatus.CONFIRMED,
                stored(registration.id()).status()
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldReturnOnlyEligibleParticipants() {

        register(101L, RegistrationStatus.CONFIRMED);
        register(102L, RegistrationStatus.ATTENDED);
        register(103L, RegistrationStatus.NO_SHOW);
        register(104L, RegistrationStatus.WAITLISTED);
        register(105L, RegistrationStatus.CANCELLED);

        List<AttendanceResponse> participants =
                serviceAt(START).getParticipants(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertEquals(3, participants.size());

        assertTrue(
                participants.stream()
                        .allMatch(
                                AttendanceResponse::attendanceEditable
                        )
        );

        assertFalse(
                participants.stream()
                        .anyMatch(participant ->
                                participant.status()
                                        == RegistrationStatus.WAITLISTED
                                || participant.status()
                                        == RegistrationStatus.CANCELLED)
        );
    }

    @Test
    void shouldRejectUnauthorizedParticipantListing() {

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> serviceAt(START).getParticipants(
                        event.getId(),
                        999L
                )
        );
    }

    @Test
    void shouldRejectMissingRegistration() {

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> serviceAt(START).markAttendance(
                        event.getId(),
                        ORGANIZER_ID,
                        99999L,
                        RegistrationStatus.ATTENDED
                )
        );
    }

    @Test
    void shouldRejectMissingEvent() {

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> serviceAt(START).getParticipants(
                        99999L,
                        ORGANIZER_ID
                )
        );
    }

    @Test
    void shouldRejectAttendanceForDraftEvent() {

        event = createEvent(false);

        Registration registration = register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        assertRejected(
                HttpStatus.CONFLICT,
                () -> mark(
                        registration,
                        RegistrationStatus.ATTENDED,
                        START
                )
        );

        verifyNoInteractions(audit);
    }

    @Test
    void shouldDisableEditingOutsideAttendanceWindow() {

        register(
                101L,
                RegistrationStatus.CONFIRMED
        );

        List<AttendanceResponse> participants =
                serviceAt(
                        WINDOW_CLOSE.plusSeconds(1)
                ).getParticipants(
                        event.getId(),
                        ORGANIZER_ID
                );

        assertEquals(1, participants.size());

        assertFalse(
                participants.getFirst()
                        .attendanceEditable()
        );
    }
}
