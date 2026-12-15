package com.campusevents.backend.event;

import java.time.Instant;

public record ReservedCapacityResponse(
        Long eventId,
        int totalCapacity,
        String reservedGroup,
        int reservedCapacity,
        int generalCapacity,
        Instant reservationReleaseAt) {

    public static ReservedCapacityResponse from(Event event) {
        return new ReservedCapacityResponse(
                event.getId(),
                event.getCapacity(),
                event.getReservedGroup(),
                event.getReservedCapacity(),
                event.getCapacity() - event.getReservedCapacity(),
                event.getReservationReleaseAt()
        );
    }
}