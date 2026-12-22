package com.campusevents.backend.registration;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class OverlappingEventRegistrationException extends ResponseStatusException {

    public static final String CODE = "OVERLAPPING_EVENT_REGISTRATION";

    public OverlappingEventRegistrationException(Long eventId, Long conflictingEventId, Long studentId) {
        super(HttpStatus.CONFLICT,
                "Student " + studentId + " already has an active registration for overlapping event "
                        + conflictingEventId + " when trying to register for event " + eventId + ".");
    }

    public String code() {
        return CODE;
    }

    public int httpStatus() {
        return HttpStatus.CONFLICT.value();
    }
}