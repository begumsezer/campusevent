
package com.campusevents.backend.dashboard;

import com.campusevents.backend.event.EventStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record EventStatisticsResponse(
        long eventId,
        String title,
        EventStatus status,
        int capacity,
        long confirmedCount,
        long occupiedCount,
        int remainingSeats,
        long waitingCount,
        long attendedCount,
        long noShowCount,
        long attendancePopulation,
        BigDecimal occupancyRate,
        BigDecimal attendanceRate,
        BigDecimal noShowRate) {

    public static EventStatisticsResponse fromCounts(
            long eventId,
            String title,
            EventStatus status,
            int capacity,
            long confirmedCount,
            long waitingCount,
            long attendedCount,
            long noShowCount) {

        long occupiedCount =
                confirmedCount + attendedCount + noShowCount;

        long attendancePopulation =
                attendedCount + noShowCount;

        return new EventStatisticsResponse(
                eventId,
                title,
                status,
                capacity,
                confirmedCount,
                occupiedCount,
                (int) Math.max(0L, capacity - occupiedCount),
                waitingCount,
                attendedCount,
                noShowCount,
                attendancePopulation,
                percentage(confirmedCount, capacity),
                percentage(attendedCount, attendancePopulation),
                percentage(noShowCount, attendancePopulation));
    }

    private static BigDecimal percentage(
            long numerator,
            long denominator) {

        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(denominator),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}
