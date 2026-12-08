

package com.campusevents.backend.event;

public record EventManagementResponse(
        Long eventId,
        EventStatus status,
        int capacity,
        long confirmedCount,
        long occupiedCount,
        long waitingCount,
        int remainingSeats,
        int cancelledRegistrations,
        boolean changed
) {

    public static EventManagementResponse from(
            Event event,
            long confirmedCount,
            long occupiedCount,
            long waitingCount,
            int cancelledRegistrations,
            boolean changed) {

        return new EventManagementResponse(
                event.getId(),
                event.getStatus(),
                event.getCapacity(),
                confirmedCount,
                occupiedCount,
                waitingCount,
                (int) Math.max(
                        0L,
                        event.getCapacity() - occupiedCount
                ),
                cancelledRegistrations,
                changed
        );
    }
}
