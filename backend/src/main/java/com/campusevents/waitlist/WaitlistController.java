package com.campusevents.waitlist;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read endpoint for a student's own registration status and waiting-list position (UR-2, SCRUM-33).
 *
 * <p>Until JWT authentication (SR-12) is available, the student is identified by the {@code X-Student-Id}
 * header. When security is merged, replace the header with the authenticated principal.</p>
 */
@RestController
public class WaitlistController {

    static final String STUDENT_HEADER = "X-Student-Id";

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @GetMapping("/api/events/{eventId}/registrations/me")
    public MyRegistrationView myRegistration(@PathVariable long eventId,
                                             @RequestHeader(STUDENT_HEADER) long studentId) {
        return waitlistService.getMyRegistration(eventId, studentId);
    }
}
