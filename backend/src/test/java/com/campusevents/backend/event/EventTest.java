

package com.campusevents.backend.event;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventTest {

    private static final Instant OPENS_AT =
            Instant.parse("2026-12-10T09:00:00Z");

    private static final Instant CLOSES_AT =
            Instant.parse("2026-12-15T09:00:00Z");

    private static final Instant STARTS_AT =
            Instant.parse("2026-12-16T09:00:00Z");

    private static final Instant ENDS_AT =
            Instant.parse("2026-12-16T12:00:00Z");

    private static final Instant CANCELLATION_DEADLINE =
            Instant.parse("2026-12-15T09:00:00Z");

    private Event createEvent(int capacity) {
        return new Event(
                1L,
                2L,
                "Robotics Workshop",
                "Campus robotics event",
                capacity,
                OPENS_AT,
                CLOSES_AT,
                STARTS_AT,
                ENDS_AT,
                CANCELLATION_DEADLINE
        );
    }

    @Test
    void shouldCreateEventWithDraftStatus() {
        Event event = createEvent(100);

        assertEquals(EventStatus.DRAFT, event.getStatus());
        assertEquals(100, event.getCapacity());
        assertEquals("Robotics Workshop", event.getTitle());
    }

    @Test
    void shouldAcceptMinimumCapacity() {
        assertDoesNotThrow(() -> createEvent(1));
    }

    @Test
    void shouldAcceptMaximumCapacity() {
        assertDoesNotThrow(() -> createEvent(5000));
    }

    @Test
    void shouldRejectCapacityBelowMinimum() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createEvent(0)
        );
    }

    @Test
    void shouldRejectCapacityAboveMaximum() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createEvent(5001)
        );
    }

    @Test
    void shouldRejectInvalidRegistrationPeriod() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Event(
                        1L, 2L,
                        "Robotics Workshop",
                        "Campus robotics event",
                        100,
                        CLOSES_AT,
                        OPENS_AT,
                        STARTS_AT,
                        ENDS_AT,
                        CANCELLATION_DEADLINE
                )
        );
    }

    @Test
    void shouldRejectRegistrationClosingAfterEventStarts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Event(
                        1L, 2L,
                        "Robotics Workshop",
                        "Campus robotics event",
                        100,
                        OPENS_AT,
                        STARTS_AT.plusSeconds(1),
                        STARTS_AT,
                        ENDS_AT,
                        CANCELLATION_DEADLINE
                )
        );
    }

    @Test
    void shouldRejectInvalidEventDuration() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Event(
                        1L, 2L,
                        "Robotics Workshop",
                        "Campus robotics event",
                        100,
                        OPENS_AT,
                        CLOSES_AT,
                        STARTS_AT,
                        STARTS_AT,
                        CANCELLATION_DEADLINE
                )
        );
    }

    @Test
    void shouldRejectCancellationDeadlineAfterEventStarts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Event(
                        1L, 2L,
                        "Robotics Workshop",
                        "Campus robotics event",
                        100,
                        OPENS_AT,
                        CLOSES_AT,
                        STARTS_AT,
                        ENDS_AT,
                        STARTS_AT.plusSeconds(1)
                )
        );
    }
}
