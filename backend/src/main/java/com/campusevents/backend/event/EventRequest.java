

package com.campusevents.backend.event;

import java.time.Instant;

public record EventRequest(
        String title,
        String description,
        int capacity,
        Instant registrationOpensAt,
        Instant registrationClosesAt,
        Instant startsAt,
        Instant endsAt,
        Instant cancellationDeadline
) {
}
