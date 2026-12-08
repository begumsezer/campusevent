
package com.campusevents.backend.attendance;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;

import java.time.Instant;

public record AttendanceResponse(
        Long registrationId,
        long eventId,
        long studentId,
        RegistrationStatus status,
        Instant joinedAt,
        boolean attendanceEditable
) {

    public static AttendanceResponse from(
            Registration registration,
            boolean attendanceEditable) {

        return new AttendanceResponse(
                registration.id(),
                registration.eventId(),
                registration.studentId(),
                registration.status(),
                registration.joinedAt(),
                attendanceEditable
        );
    }
}
