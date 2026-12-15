package com.campusevents.backend.event;

import java.time.Instant;

public record ReservedCapacityRequest(
        String reservedGroup,
        Integer reservedSeats,
        Integer reservedPercentage,
        Instant reservationReleaseAt) {
}