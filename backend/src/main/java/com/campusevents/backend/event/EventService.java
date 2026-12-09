

package com.campusevents.backend.event;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class EventService implements EventLookup {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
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

        return eventRepository.save(event);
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

        return eventRepository.save(event);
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

        event.publish(now);

        return eventRepository.save(event);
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
                event.getStartsAt()
        );
    }
}
