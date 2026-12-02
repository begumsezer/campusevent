package com.campusevents.registration;

/** BR-1 / SR-1: the student already has an active (CONFIRMED or WAITLISTED) registration for the event. */
public class DuplicateRegistrationException extends RuntimeException {

    public static final String CODE = "DUPLICATE_REGISTRATION";

    public DuplicateRegistrationException(long eventId, long studentId) {
        super("Student " + studentId + " already has an active registration for event " + eventId);
    }
}
