package com.campusevents.backend.registration;

import java.time.Instant;

import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.RegistrationStatus;

final class WaitlistWithdrawal {
    private WaitlistWithdrawal() {
    }

    static boolean isAllowed(RegistrationStatus registration, EventStatus event, Instant deadline, Instant now) {
        return registration == RegistrationStatus.WAITLISTED
                && (event == EventStatus.PUBLISHED || event == EventStatus.REGISTRATION_CLOSED)
                && now.isBefore(deadline);
    }
}
