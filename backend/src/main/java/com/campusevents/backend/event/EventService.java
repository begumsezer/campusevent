

package com.campusevents.backend.event;

import org.springframework.stereotype.Service;

import java.time.Instant;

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
