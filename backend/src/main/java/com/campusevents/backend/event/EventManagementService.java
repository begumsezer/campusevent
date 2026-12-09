
package com.campusevents.backend.event;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Service
public class EventManagementService {

    private final EventService eventService;
    private final EventRepository eventRepository;
    private final EventCapacityService capacityService;
    private final RegistrationRepository registrationRepository;
    private final EventManagementEffects effects;
    private final Clock clock;

    public EventManagementService(
            EventService eventService,
            EventRepository eventRepository,
            EventCapacityService capacityService,
            RegistrationRepository registrationRepository,
            EventManagementEffects effects,
            Clock clock) {

        this.eventService = eventService;
        this.eventRepository = eventRepository;
        this.capacityService = capacityService;
        this.registrationRepository = registrationRepository;
        this.effects = effects;
        this.clock = clock;
    }

    @Transactional
    public EventManagementResponse cancelEvent(
            long eventId,
            long organizerId) {

        Event event = eventService.findOwnedEventForUpdate(
                eventId,
                organizerId
        );

        synchronized (event) {

            Instant now = clock.instant();

            if (event.getStatus() == EventStatus.CANCELLED) {

                return createResponse(
                        event,
                        0,
                        false
                );
            }

            rejectCompletedEvent(event, now);

            EventStatus previousStatus =
                    event.getStatus();

            event.cancel();

            eventRepository.save(event);

            effects.recordAudit(
                    organizerId,
                    "EVENT",
                    eventId,
                    previousStatus.name(),
                    EventStatus.CANCELLED.name(),
                    now
            );

            int cancelledRegistrations = 0;

            Set<Long> notifiedStudents =
                    new HashSet<>();

            for (Registration registration :
                    registrationRepository.findByEventId(eventId)) {

                if (!registration.isActive()) {
                    continue;
                }

                RegistrationStatus previousRegistrationStatus =
                        registration.status();

                Registration cancelled =
                        registration.withStatus(
                                RegistrationStatus.CANCELLED
                        );

                registrationRepository.save(cancelled);

                cancelledRegistrations++;

                effects.recordAudit(
                        organizerId,
                        "REGISTRATION",
                        registration.id(),
                        previousRegistrationStatus.name(),
                        RegistrationStatus.CANCELLED.name(),
                        now
                );

                if (notifiedStudents.add(
                        registration.studentId())) {

                    effects.notifyCancellation(
                            registration.studentId(),
                            eventId,
                            event.getTitle(),
                            now
                    );
                }
            }

            return createResponse(
                    event,
                    cancelledRegistrations,
                    true
            );
        }
    }

    @Transactional
    public EventManagementResponse changeCapacity(
            long eventId,
            long organizerId,
            Integer newCapacity) {

        Event event = eventService.findOwnedEventForUpdate(
                eventId,
                organizerId
        );

        synchronized (event) {

            if (newCapacity == null
                    || newCapacity < 1
                    || newCapacity > 5000) {

                throw new IllegalArgumentException(
                        "Capacity must be between 1 and 5000."
                );
            }

            Instant now = clock.instant();

            rejectCompletedEvent(event, now);

            if (event.getStatus() == EventStatus.CANCELLED) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cancelled event capacity cannot be changed."
                );
            }

            long occupiedCount =
                    capacityService.occupiedCount(eventId);

            int previousCapacity =
                    event.getCapacity();

            boolean changed =
                    event.changeCapacity(
                            newCapacity,
                            occupiedCount
                    );

            if (changed) {

                eventRepository.save(event);

                effects.recordAudit(
                        organizerId,
                        "EVENT",
                        eventId,
                        "CAPACITY:" + previousCapacity,
                        "CAPACITY:" + newCapacity,
                        now
                );
            }

            return createResponse(
                    event,
                    0,
                    changed
            );
        }
    }

    private void rejectCompletedEvent(
            Event event,
            Instant now) {

        boolean eventEnded =
                (event.getStatus() == EventStatus.PUBLISHED
                        || event.getStatus()
                        == EventStatus.REGISTRATION_CLOSED)
                        && !now.isBefore(event.getEndsAt());

        if (event.getStatus() == EventStatus.COMPLETED
                || eventEnded) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed events cannot be modified."
            );
        }
    }

    private EventManagementResponse createResponse(
            Event event,
            int cancelledRegistrations,
            boolean changed) {

        long confirmedCount =
                capacityService.confirmedCount(
                        event.getId()
                );

        long occupiedCount =
                capacityService.occupiedCount(
                        event.getId()
                );

        long waitingCount =
                registrationRepository
                        .findByEventId(event.getId())
                        .stream()
                        .filter(registration ->
                                registration.status()
                                        == RegistrationStatus.WAITLISTED)
                        .count();

        return EventManagementResponse.from(
                event,
                confirmedCount,
                occupiedCount,
                waitingCount,
                cancelledRegistrations,
                changed
        );
    }
}
