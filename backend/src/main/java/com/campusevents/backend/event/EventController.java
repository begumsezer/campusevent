

package com.campusevents.backend.event;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.registration.OrganizerCancellationService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/organizer/events")
@PreAuthorize("hasRole('ORGANIZER')")
public class EventController {

    private final EventService eventService;
    private final UserRepository userRepository;
    private final Clock clock;
    private final OrganizerCancellationService cancellations;

    public EventController(
            EventService eventService,
            UserRepository userRepository,
            Clock clock,
            OrganizerCancellationService cancellations) {

        this.eventService = eventService;
        this.userRepository = userRepository;
        this.clock = clock;
        this.cancellations = cancellations;
    }

    @PostMapping
    public ResponseEntity<Event> createEvent(
            @RequestBody EventRequest request,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        Event event = eventService.createEvent(
                organizer.getId(),
                request.title(),
                request.description(),
                request.capacity(),
                request.registrationOpensAt(),
                request.registrationClosesAt(),
                request.startsAt(),
                request.endsAt(),
                request.cancellationDeadline()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(event);
    }

    @PutMapping("/{eventId:[0-9]+}")
    public ResponseEntity<Event> updateEvent(
            @PathVariable Long eventId,
            @RequestBody EventRequest request,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        Event event = eventService.updateEvent(
                eventId,
                organizer.getId(),
                request
        );

        return ResponseEntity.ok(event);
    }

    @PostMapping("/{eventId:[0-9]+}/publish")
    public ResponseEntity<Event> publishEvent(
            @PathVariable Long eventId,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        Event event = eventService.publishEvent(
                eventId,
                organizer.getId(),
                clock.instant()
        );

        return ResponseEntity.ok(event);
    }

    @PutMapping("/{eventId:[0-9]+}/reserved-capacity")
    public ResponseEntity<ReservedCapacityResponse> configureReservedCapacity(
            @PathVariable Long eventId,
            @RequestBody ReservedCapacityRequest request,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);
        Event event = eventService.configureReservedCapacity(eventId, organizer.getId(), request);
        return ResponseEntity.ok(ReservedCapacityResponse.from(event));
    }

    @GetMapping("/{eventId:[0-9]+}/reserved-capacity")
    public ResponseEntity<ReservedCapacityResponse> getReservedCapacity(
            @PathVariable Long eventId,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);
        return ResponseEntity.ok(eventService.getReservedCapacity(eventId, organizer.getId()));
    }

    @DeleteMapping("/{eventId:[0-9]+}/registrations/{registrationId:[0-9]+}")
    public ResponseEntity<Void> cancelRegistration(@PathVariable long eventId, @PathVariable long registrationId,
            Authentication authentication) {
        cancellations.cancelRegistration(eventId, getOrganizer(authentication).getId(), registrationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<Event>> getOrganizerEvents(
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        eventService.closeExpiredRegistrations(
                clock.instant()
        );

        return ResponseEntity.ok(
                eventService.getOrganizerEvents(
                        organizer.getId()
                )
        );
    }

    private User getOrganizer(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        User organizer = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Organizer account not found."
                ));

        if (!organizer.isActive()
                || organizer.getRole() != Role.ORGANIZER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        return organizer;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            IllegalArgumentException exception) {

        return ResponseEntity
                .badRequest()
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleInvalidState(
            IllegalStateException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("error", exception.getMessage()));
    }
}
