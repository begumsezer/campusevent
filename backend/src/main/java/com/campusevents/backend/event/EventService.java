package com.campusevents.backend.event;

import com.campusevents.backend.audit.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class EventService implements EventLookup {

    private final EventRepository eventRepository;
    private AuditLogService auditLogService;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Autowired(required = false)
    void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional
    public Event createEvent(
            Long organizerId,
            String title,
            String description,
            int capacity,
            Instant registrationOpensAt,
            Instant registrationClosesAt,
            Instant startsAt,
            Instant endsAt,
            Instant cancellationDeadline) {

        if (organizerId == null) {
            throw new IllegalArgumentException(
                    "Organizer ID is required."
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Event title is required."
            );
        }

        Event event = new Event(
                null,
                organizerId,
                title.trim(),
                description,
                capacity,
                registrationOpensAt,
                registrationClosesAt,
                startsAt,
                endsAt,
                cancellationDeadline
        );

        Event saved = eventRepository.save(event);
        if (auditLogService != null) {
            auditLogService.record(
                    organizerId,
                    "EVENT_CREATED",
                    "EVENT",
                    saved.getId(),
                    null,
                    "STATUS:" + saved.getStatus() + ",CAPACITY:" + saved.getCapacity()
            );
        }
        return saved;
    }

    @Transactional
    public Event updateEvent(
            Long eventId,
            Long organizerId,
            EventRequest request) {

        Event event = findOwnedEventForUpdate(
                eventId,
                organizerId
        );

        String oldState = "TITLE:" + event.getTitle() + ",CAPACITY:" + event.getCapacity();

        event.update(
                request.title(),
                request.description(),
                request.capacity(),
                request.registrationOpensAt(),
                request.registrationClosesAt(),
                request.startsAt(),
                request.endsAt(),
                request.cancellationDeadline()
        );

        Event saved = eventRepository.save(event);
        if (auditLogService != null) {
            auditLogService.record(
                    organizerId,
                    "EVENT_UPDATED",
                    "EVENT",
                    saved.getId(),
                    oldState,
                    "TITLE:" + saved.getTitle() + ",CAPACITY:" + saved.getCapacity()
            );
        }
        return saved;
    }

    @Transactional
    public Event publishEvent(
            Long eventId,
            Long organizerId,
            Instant now) {

        Event event = findOwnedEventForUpdate(
                eventId,
                organizerId
        );

        EventStatus previous = event.getStatus();

        event.publish(now);

        Event saved = eventRepository.save(event);
        if (auditLogService != null) {
            auditLogService.record(
                    organizerId,
                    "EVENT_PUBLISHED",
                    "EVENT",
                    saved.getId(),
                    previous.name(),
                    saved.getStatus().name(),
                    now
            );
        }
        return saved;
    }


    @Transactional
    public Event configureReservedCapacity(
            Long eventId,
            Long organizerId,
            ReservedCapacityRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Reserved capacity request is required.");
        }

        Event event = findOwnedEventForUpdate(eventId, organizerId);
        String oldState = "GROUP:" + event.getReservedGroup() + ",RESERVED:" + event.getReservedCapacity();

        event.configureReservedCapacity(
                request.reservedGroup(),
                request.reservedSeats(),
                request.reservedPercentage(),
                request.reservationReleaseAt()
        );

        Event saved = eventRepository.save(event);
        if (auditLogService != null) {
            auditLogService.record(
                    organizerId,
                    "RESERVED_CAPACITY_UPDATED",
                    "EVENT",
                    saved.getId(),
                    oldState,
                    "GROUP:" + saved.getReservedGroup() + ",RESERVED:" + saved.getReservedCapacity()
            );
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public ReservedCapacityResponse getReservedCapacity(Long eventId, Long organizerId) {
        Event event = findOwnedEvent(eventId, organizerId);
        return ReservedCapacityResponse.from(event);
    }
    @Transactional(readOnly = true)
    public List<Event> getOrganizerEvents(
            Long organizerId) {

        return eventRepository.findByOrganizerId(
                organizerId
        );
    }

    @Transactional
    public List<Event> getPublishedEvents(Instant now) {

        closeExpiredRegistrations(now);

        return eventRepository.findAll()
                .stream()
                .filter(event ->
                        event.getStatus() == EventStatus.PUBLISHED)
                .filter(event ->
                        event.getStartsAt().isAfter(now))
                .toList();
    }

    @Transactional
    public void closeExpiredRegistrations(Instant now) {

        for (Event candidate : eventRepository.findAll()) {

            boolean closureDue =
                    candidate.getStatus() == EventStatus.PUBLISHED
                    && !now.isBefore(
                            candidate.getRegistrationClosesAt()
                    );

            boolean completionDue =
                    (candidate.getStatus() == EventStatus.PUBLISHED
                    || candidate.getStatus()
                            == EventStatus.REGISTRATION_CLOSED)
                    && !now.isBefore(candidate.getEndsAt());

            if (!closureDue && !completionDue) {
                continue;
            }

            Event event = eventRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);

            if (event == null) {
                continue;
            }

            boolean registrationClosed =
                    event.closeRegistrationIfDue(now);

            boolean eventCompleted =
                    event.completeIfDue(now);

            if (registrationClosed || eventCompleted) {
                eventRepository.save(event);
            }
        }
    }

    @Transactional(readOnly = true)
    public Event findOwnedEvent(
            Long eventId,
            Long organizerId) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found."
                        )
                );

        validateOwnership(event, organizerId);

        return event;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Event findOwnedEventForUpdate(
            Long eventId,
            Long organizerId) {

        Event event = eventRepository
                .findByIdForUpdate(eventId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found."
                        )
                );

        validateOwnership(event, organizerId);

        return event;
    }

    private void validateOwnership(
            Event event,
            Long organizerId) {

        if (organizerId == null
                || !Objects.equals(
                        event.getOrganizerId(),
                        organizerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only manage your own events."
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public EventSnapshot findById(Long eventId) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Event not found."
                        )
                );

        return new EventSnapshot(
                event.getId(),
                event.getCapacity(),
                event.getStatus(),
                event.getRegistrationOpensAt(),
                event.getRegistrationClosesAt(),
                event.getCancellationDeadline(),
                event.getStartsAt(),
                event.getEndsAt(),
                event.getReservedGroup(),
                event.getReservedCapacity(),
                event.getReservationReleaseAt()
        );
    }
}