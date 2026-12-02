package com.campusevents.registration;

import java.time.Instant;
import java.util.Objects;

/**
 * A student's registration for an event.
 *
 * <p>Temporary domain model until the JPA entity of C2 (Registration) is merged.
 * Field names follow the SRS: id, eventId, studentId, status, joinedAt.</p>
 */
public record Registration(Long id, long eventId, long studentId, RegistrationStatus status, Instant joinedAt) {

    public Registration {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(joinedAt, "joinedAt");
    }

    public static Registration newRegistration(long eventId, long studentId, RegistrationStatus status, Instant joinedAt) {
        return new Registration(null, eventId, studentId, status, joinedAt);
    }

    public boolean isActive() {
        return status.isActive();
    }

    public Registration withId(long newId) {
        return new Registration(newId, eventId, studentId, status, joinedAt);
    }

    public Registration withStatus(RegistrationStatus newStatus) {
        return new Registration(id, eventId, studentId, newStatus, joinedAt);
    }
}
