
package com.campusevents.backend.attendance;

import com.campusevents.registration.RegistrationStatus;

public record AttendanceRequest(
        RegistrationStatus status
) {
}
