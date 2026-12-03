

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

import java.util.Map;

@RestController
@RequestMapping("/api/organizer/events")
@PreAuthorize("hasRole('ORGANIZER')")
public class EventController {

    private final EventService eventService;
    private final UserRepository userRepository;

    public EventController(
            EventService eventService,
            UserRepository userRepository) {

        this.eventService = eventService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<Event> createEvent(
            @RequestBody EventRequest request,
            Authentication authentication) {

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

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            IllegalArgumentException exception) {

        return ResponseEntity
                .badRequest()
                .body(Map.of("error", exception.getMessage()));
    }
}
