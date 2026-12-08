

package com.campusevents.backend.event;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class EventService implements EventLookup {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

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

    public Event updateEvent(
            Long eventId,
            Long organizerId,
            EventRequest request) {

        Event event = findOwnedEvent(eventId, organizerId);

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

    public Event publishEvent(
            Long eventId,
            Long organizerId,
            Instant now) {

        Event event = findOwnedEvent(eventId, organizerId);

        event.publish(now);

        return eventRepository.save(event);
    }

    public List<Event> getOrganizerEvents(
            Long organizerId) {

        return eventRepository.findByOrganizerId(
                organizerId
        );
    }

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

    public void closeExpiredRegistrations(Instant now) {

        for (Event event : eventRepository.findAll()) {

            boolean registrationClosed =
                    event.closeRegistrationIfDue(now);

            boolean eventCompleted =
                    event.completeIfDue(now);

            if (registrationClosed || eventCompleted) {
                eventRepository.save(event);
            }
        }
    }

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

        if (organizerId == null
                || !Objects.equals(
                        event.getOrganizerId(),
                        organizerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only manage your own events."
            );
        }

        return event;
    }

    @Override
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
                event.getRegistrationClosesAt()
        );
    }
}
