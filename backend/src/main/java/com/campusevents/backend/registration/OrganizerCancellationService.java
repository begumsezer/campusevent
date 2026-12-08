package com.campusevents.backend.registration;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventRepository;
import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

@Service
public class OrganizerCancellationService {
    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final RegistrationService changes;
    private final Clock clock;

    public OrganizerCancellationService(EventRepository events, RegistrationRepository registrations,
            RegistrationService changes, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.changes = changes;
        this.clock = clock;
    }

    public void cancelRegistration(long eventId, long organizerId, long registrationId) {
        changes.forEvent(eventId, () -> {
            Event event = ownedEvent(eventId, organizerId);
            var registration = registrations.findById(registrationId)
                    .filter(candidate -> candidate.eventId() == eventId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found."));
            if (registration.status() == RegistrationStatus.CANCELLED) return null;
            Instant now = clock.instant();
            requireCancellable(event, now);
            if (!registration.isActive()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Registration is no longer active.");
            }
            changes.cancelAndPromote(registration, event.getStartsAt(), now);
            changes.notifyStudent(registration.studentId(), "ORGANIZER_CANCELLATION",
                    "The organizer cancelled your registration for " + event.getTitle() + ".");
            return null;
        });
    }

    public void cancelEvent(long eventId, long organizerId) {
        changes.forEvent(eventId, () -> {
            Event event = ownedEvent(eventId, organizerId);
            if (event.getStatus() == EventStatus.CANCELLED) return null;
            requireCancellable(event, clock.instant());

            var affected = registrations.findByEventId(eventId).stream()
                    .filter(registration -> registration.isActive()).toList();
            event.cancel();
            events.save(event);
            registrations.updateStatuses(affected.stream()
                    .map(registration -> registration.withStatus(RegistrationStatus.CANCELLED)).toList());

            affected.stream().map(registration -> registration.studentId()).distinct()
                    .forEach(studentId -> changes.notifyStudent(studentId, "EVENT_CANCELLATION",
                            event.getTitle() + " was cancelled."));
            return null;
        });
    }

    private Event ownedEvent(long eventId, long organizerId) {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found."));
        if (!Objects.equals(event.getOrganizerId(), organizerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage your own events.");
        }
        return event;
    }

    private void requireCancellable(Event event, Instant now) {
        if ((event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.REGISTRATION_CLOSED)
                || !now.isBefore(event.getStartsAt())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "The event can no longer be cancelled.");
        }
    }
}
