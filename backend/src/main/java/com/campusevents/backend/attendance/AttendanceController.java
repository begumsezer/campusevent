
package com.campusevents.backend.attendance;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/organizer/events")
@PreAuthorize("hasRole('ORGANIZER')")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final UserRepository userRepository;

    public AttendanceController(
            AttendanceService attendanceService,
            UserRepository userRepository) {

        this.attendanceService = attendanceService;
        this.userRepository = userRepository;
    }

    @GetMapping("/{eventId:[0-9]+}/participants")
    public List<AttendanceResponse> getParticipants(
            @PathVariable long eventId,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        return attendanceService.getParticipants(
                eventId,
                organizer.getId()
        );
    }

    @PatchMapping(
            "/{eventId:[0-9]+}/participants/"
                    + "{registrationId:[0-9]+}/attendance"
    )
    public AttendanceResponse markAttendance(
            @PathVariable long eventId,
            @PathVariable long registrationId,
            @RequestBody AttendanceRequest request,
            Authentication authentication) {

        User organizer = getOrganizer(authentication);

        if (request == null || request.status() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attendance status is required."
            );
        }

        return attendanceService.markAttendance(
                eventId,
                organizer.getId(),
                registrationId,
                request.status()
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
}
