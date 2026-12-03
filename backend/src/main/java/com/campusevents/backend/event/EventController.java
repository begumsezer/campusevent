

package com.campusevents.backend.event;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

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

    public EventController(
            EventService eventService,
            UserRepository userRepository,
            Clock clock) {

        this.eventService = eventService;
        this.userRepository = userRepository;
        this.clock = clock;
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
