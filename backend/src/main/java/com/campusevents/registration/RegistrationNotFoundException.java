package com.campusevents.registration;

/** The student has no registration for the requested event. */
public class RegistrationNotFoundException extends RuntimeException {

    public static final String CODE = "REGISTRATION_NOT_FOUND";

    public RegistrationNotFoundException(long eventId, long studentId) {
        super("Student " + studentId + " has no registration for event " + eventId);
    }
}
