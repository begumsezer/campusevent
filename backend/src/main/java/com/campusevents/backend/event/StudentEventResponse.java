

package com.campusevents.backend.event;

import java.time.Instant;

public record StudentEventResponse(
        Long id,
        Long organizerId,
        String title,
        String description,
        int capacity,
        long registeredCount,
        int remainingSeats,
        boolean full,
        Instant registrationOpensAt,
        Instant registrationClosesAt,
        Instant startsAt,
        Instant endsAt,
        Instant cancellationDeadline,
        EventStatus status
) {

    public static StudentEventResponse from(
            Event event,
            long confirmedCount) {

        int remainingSeats = (int) Math.max(
                0L,
                event.getCapacity() - confirmedCount
        );

        return new StudentEventResponse(
                event.getId(),
                event.getOrganizerId(),
                event.getTitle(),
                event.getDescription(),
                event.getCapacity(),
                confirmedCount,
                remainingSeats,
                remainingSeats == 0,
                event.getRegistrationOpensAt(),
                event.getRegistrationClosesAt(),
                event.getStartsAt(),
                event.getEndsAt(),
                event.getCancellationDeadline(),
                event.getStatus()
        );
    }
}
