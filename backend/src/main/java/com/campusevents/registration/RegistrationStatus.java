package com.campusevents.registration;

/**
 * Lifecycle states of a registration (see SRS state diagram).
 * CONFIRMED and WAITLISTED are "active" states for BR-1 (one active registration per student and event).
 */
public enum RegistrationStatus {
    CONFIRMED,
    WAITLISTED,
    CANCELLED,
    ATTENDED,
    NO_SHOW;

    public boolean isActive() {
        return this == CONFIRMED || this == WAITLISTED;
    }
}
