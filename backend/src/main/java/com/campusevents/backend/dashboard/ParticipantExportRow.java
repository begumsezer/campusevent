
package com.campusevents.backend.dashboard;

import com.campusevents.registration.RegistrationStatus;

import java.time.Instant;

public record ParticipantExportRow(
        long registrationId,
        long studentId,
        String fullName,
        RegistrationStatus status,
        Instant joinedAt) {
}
