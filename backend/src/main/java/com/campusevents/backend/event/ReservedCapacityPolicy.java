package com.campusevents.backend.event;

import java.time.Instant;
import java.util.Objects;

public final class ReservedCapacityPolicy {

    public record SeatAvailability(int totalRemaining, int generalRemaining, int reservedRemaining) {
    }

    private ReservedCapacityPolicy() {
    }

    public static int resolveReservedSeats(int totalCapacity, Integer reservedSeats, Integer reservedPercentage) {
        if (reservedSeats != null && reservedPercentage != null) {
            throw new IllegalArgumentException("Specify either reserved seats or reserved percentage, not both.");
        }
        if (reservedPercentage != null) {
            if (reservedPercentage < 0 || reservedPercentage > 100) {
                throw new IllegalArgumentException("Reserved percentage must be between 0 and 100.");
            }
            return (int) Math.floor((totalCapacity * (double) reservedPercentage) / 100.0);
        }
        if (reservedSeats != null) {
            if (reservedSeats < 0 || reservedSeats > totalCapacity) {
                throw new IllegalArgumentException("Reserved capacity must be between 0 and total event capacity.");
            }
            return reservedSeats;
        }
        return 0;
    }

    public static void validate(
            int totalCapacity,
            String reservedGroup,
            int reservedCapacity,
            Instant reservationReleaseAt,
            Instant startsAt) {

        if (reservedCapacity < 0 || reservedCapacity > totalCapacity) {
            throw new IllegalArgumentException("Reserved capacity must be between 0 and total event capacity.");
        }
        if (reservedCapacity == 0) {
            return;
        }
        if (reservedGroup == null || reservedGroup.isBlank()) {
            throw new IllegalArgumentException("Eligible group is required when reserved capacity is greater than 0.");
        }
        if (reservationReleaseAt == null) {
            throw new IllegalArgumentException("Reservation release time is required when reserved capacity is greater than 0.");
        }
        if (startsAt != null && reservationReleaseAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("Reservation release time cannot be after event start.");
        }
    }

    public static boolean isReservationActive(EventSnapshot event, Instant now) {
        return event.hasReservedCapacity() && now.isBefore(event.reservationReleaseAt());
    }

    public static boolean isEligibleMember(String reservedGroup, String studentGroup) {
        return reservedGroup != null
                && !reservedGroup.isBlank()
                && studentGroup != null
                && Objects.equals(reservedGroup.trim().toLowerCase(), studentGroup.trim().toLowerCase());
    }

    public static SeatAvailability calculateAvailability(
            EventSnapshot event,
            long totalOccupied,
            long eligibleOccupied,
            Instant now) {

        int totalRemaining = Math.max(0, event.capacity() - (int) totalOccupied);
        if (!isReservationActive(event, now)) {
            return new SeatAvailability(totalRemaining, totalRemaining, 0);
        }
        int reservedRemaining = Math.max(0, event.reservedCapacity() - (int) eligibleOccupied);
        int generalRemaining = Math.max(0, totalRemaining - reservedRemaining);
        return new SeatAvailability(totalRemaining, generalRemaining, Math.min(totalRemaining, reservedRemaining));
    }

    public static boolean canOccupySeat(
            EventSnapshot event,
            String studentGroup,
            long totalOccupied,
            long eligibleOccupied,
            Instant now) {

        SeatAvailability availability = calculateAvailability(event, totalOccupied, eligibleOccupied, now);
        if (availability.totalRemaining() <= 0) {
            return false;
        }
        if (!isReservationActive(event, now)) {
            return true;
        }
        if (isEligibleMember(event.reservedGroup(), studentGroup)) {
            return true;
        }
        return availability.generalRemaining() > 0;
    }
}