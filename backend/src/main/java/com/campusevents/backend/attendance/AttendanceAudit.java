
package com.campusevents.backend.attendance;

import com.campusevents.registration.RegistrationStatus;

import java.time.Instant;

public interface AttendanceAudit {

    void record(
            long organizerId,
            long registrationId,
            RegistrationStatus oldStatus,
            RegistrationStatus newStatus,
            Instant timestamp
    );
}
