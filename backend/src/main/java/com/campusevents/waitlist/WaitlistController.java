package com.campusevents.waitlist;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.campusevents.backend.auth.StudentIdentity;

@RestController
@PreAuthorize("hasRole('STUDENT')")
public class WaitlistController {
    private final WaitlistService waitlistService;
    private final StudentIdentity students;

    public WaitlistController(WaitlistService waitlistService, StudentIdentity students) {
        this.waitlistService = waitlistService;
        this.students = students;
    }

    @GetMapping("/api/events/{eventId}/registrations/me")
    public MyRegistrationView myRegistration(@PathVariable long eventId, Authentication authentication) {
        return waitlistService.getMyRegistration(eventId, students.requireId(authentication));
    }
}
