package com.campusevents.backend.registration;

import java.time.Instant;

import com.campusevents.registration.RegistrationStatus;

public record StudentRegistrationView(
        long id, long eventId, String eventTitle, Instant startsAt,
        RegistrationStatus status, Integer waitlistPosition, boolean canWithdraw, boolean canCancel) {
}
