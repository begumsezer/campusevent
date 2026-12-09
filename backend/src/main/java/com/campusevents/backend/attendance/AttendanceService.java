
package com.campusevents.backend.attendance;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;
import com.campusevents.backend.event.EventStatus;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

@Service
public class AttendanceService {

    private static final Duration EARLY_ATTENDANCE_WINDOW =
            Duration.ofMinutes(30);

    private static final Duration CORRECTION_WINDOW =
            Duration.ofHours(24);

    private final EventService eventService;
    private final RegistrationRepository registrationRepository;
    private final AttendanceAudit attendanceAudit;
    private final Clock clock;

    public AttendanceService(
            EventService eventService,
            RegistrationRepository registrationRepository,
            AttendanceAudit attendanceAudit,
            Clock clock) {

        this.eventService = eventService;
        this.registrationRepository = registrationRepository;
        this.attendanceAudit = attendanceAudit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getParticipants(
            long eventId,
            long organizerId) {

        Event event = eventService.findOwnedEvent(
                eventId,
                organizerId
        );

        boolean editable =
                allowsAttendance(event)
                        && isWithinAttendanceWindow(
                                event,
                                clock.instant()
                        );

        return registrationRepository
                .findByEventId(eventId)
                .stream()
                .filter(registration ->
                        isEligibleParticipant(
                                registration.status()
                        ))
                .sorted(
                        Comparator.comparing(
                                Registration::joinedAt
                        ).thenComparing(
                                Registration::id
                        )
                )
                .map(registration ->
                        AttendanceResponse.from(
                                registration,
                                editable
                        ))
                .toList();
    }

    @Transactional
    public AttendanceResponse markAttendance(
            long eventId,
            long organizerId,
            long registrationId,
            RegistrationStatus targetStatus) {

        Event event = eventService.findOwnedEventForUpdate(
                eventId,
                organizerId
        );

        synchronized (event) {

            validateTargetStatus(targetStatus);

            Instant now = clock.instant();

            validateEventState(event);
            validateAttendanceWindow(event, now);

            Registration registration =
                    findEventRegistration(
                            eventId,
                            registrationId
                    );

            validateRegistrationStatus(
                    registration.status()
            );

            RegistrationStatus previousStatus =
                    registration.status();

            if (previousStatus == targetStatus) {

                return AttendanceResponse.from(
                        registration,
                        true
                );
            }

            Registration updated =
                    registration.withStatus(targetStatus);

            Registration saved =
                    registrationRepository.save(updated);

            attendanceAudit.record(
                    organizerId,
                    registrationId,
                    previousStatus,
                    targetStatus,
                    now
            );

            return AttendanceResponse.from(
                    saved,
                    true
            );
        }
    }

    private Registration findEventRegistration(
            long eventId,
            long registrationId) {

        return registrationRepository
                .findById(registrationId)
                .filter(registration ->
                        registration.eventId() == eventId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Registration not found for this event."
                        )
                );
    }

    private void validateTargetStatus(
            RegistrationStatus status) {

        if (status != RegistrationStatus.ATTENDED
                && status != RegistrationStatus.NO_SHOW) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attendance status must be ATTENDED or NO_SHOW."
            );
        }
    }

    private boolean isEligibleParticipant(
            RegistrationStatus status) {

        return status == RegistrationStatus.CONFIRMED
                || status == RegistrationStatus.ATTENDED
                || status == RegistrationStatus.NO_SHOW;
    }

    private void validateRegistrationStatus(
            RegistrationStatus status) {

        if (!isEligibleParticipant(status)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration is not eligible for attendance."
            );
        }
    }

    private boolean allowsAttendance(Event event) {

        EventStatus status = event.getStatus();

        return status == EventStatus.PUBLISHED
                || status == EventStatus.REGISTRATION_CLOSED
                || status == EventStatus.COMPLETED;
    }

    private void validateEventState(Event event) {

        if (!allowsAttendance(event)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Event does not allow attendance management."
            );
        }
    }

    private boolean isWithinAttendanceWindow(
            Event event,
            Instant now) {

        Instant windowOpensAt =
                event.getStartsAt()
                        .minus(EARLY_ATTENDANCE_WINDOW);

        Instant windowClosesAt =
                event.getEndsAt()
                        .plus(CORRECTION_WINDOW);

        return !now.isBefore(windowOpensAt)
                && !now.isAfter(windowClosesAt);
    }

    private void validateAttendanceWindow(
            Event event,
            Instant now) {

        if (!isWithinAttendanceWindow(event, now)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Attendance is outside the permitted time window."
            );
        }
    }
}
