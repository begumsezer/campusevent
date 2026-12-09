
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
public class EventManagementController {

    private final EventManagementService managementService;
    private final UserRepository userRepository;

    public EventManagementController(
            EventManagementService managementService,
            UserRepository userRepository) {

        this.managementService = managementService;
        this.userRepository = userRepository;
    }

    @PostMapping("/{eventId:[0-9]+}/cancel")
    public EventManagementResponse cancelEvent(
            @PathVariable long eventId,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        return managementService.cancelEvent(
                eventId,
                organizer.getId()
        );
    }

    @PatchMapping("/{eventId:[0-9]+}/capacity")
    public EventManagementResponse changeCapacity(
            @PathVariable long eventId,
            @RequestBody CapacityChangeRequest request,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        if (request == null || request.capacity() == null) {

            throw new IllegalArgumentException(
                    "Capacity is required."
            );
        }

        return managementService.changeCapacity(
                eventId,
                organizer.getId(),
                request.capacity()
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
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Organizer account not found."
                        )
                );

        if (!organizer.isActive()
                || organizer.getRole() != Role.ORGANIZER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        return organizer;
    }

    @ExceptionHandler(CapacityBelowConfirmedException.class)
    public ResponseEntity<Map<String, Object>>
            handleCapacityBelowConfirmed(
                    CapacityBelowConfirmedException exception) {

        return ResponseEntity
                .status(422)
                .body(Map.of(
                        "error", "CAPACITY_BELOW_CONFIRMED",
                        "message", exception.getMessage(),
                        "requestedCapacity",
                        exception.getRequestedCapacity(),
                        "occupiedCount",
                        exception.getOccupiedCount()
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>>
            handleValidation(
                    IllegalArgumentException exception) {

        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "error", exception.getMessage()
                ));
    }
}
