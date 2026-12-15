package com.campusevents.backend.registration;

import java.time.Instant;

import com.campusevents.backend.event.EventStatus;

final class StudentCancellationPolicy {
    private StudentCancellationPolicy() {
    }

    static boolean isCancellableEventStatus(EventStatus event) {
        return event == EventStatus.PUBLISHED || event == EventStatus.REGISTRATION_CLOSED;
    }

    static boolean isAllowed(EventStatus event, Instant deadline, Instant now) {
        return isCancellableEventStatus(event) && now.isBefore(deadline);
    }

    static boolean isWaitlistWithdrawalAllowed(EventStatus event, Instant startsAt, Instant now) {
        return isCancellableEventStatus(event) && now.isBefore(startsAt);
    }
}