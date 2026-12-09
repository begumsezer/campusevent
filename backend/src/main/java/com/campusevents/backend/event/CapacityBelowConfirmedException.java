
package com.campusevents.backend.event;

public class CapacityBelowConfirmedException
        extends RuntimeException {

    private final int requestedCapacity;
    private final long occupiedCount;

    public CapacityBelowConfirmedException(
            int requestedCapacity,
            long occupiedCount) {

        super(
                "Requested capacity cannot be below "
                        + "the occupied seat count."
        );

        this.requestedCapacity = requestedCapacity;
        this.occupiedCount = occupiedCount;
    }

    public int getRequestedCapacity() {
        return requestedCapacity;
    }

    public long getOccupiedCount() {
        return occupiedCount;
    }
}
