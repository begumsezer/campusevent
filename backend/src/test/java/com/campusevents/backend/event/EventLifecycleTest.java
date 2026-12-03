

package com.campusevents.backend.event;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventLifecycleTest {

    private static final Instant OPENS_AT =
            Instant.parse("2026-12-10T09:00:00Z");

    private static final Instant CLOSES_AT =
            Instant.parse("2026-12-15T09:00:00Z");

    private static final Instant STARTS_AT =
            Instant.parse("2026-12-16T09:00:00Z");

    private static final Instant ENDS_AT =
            Instant.parse("2026-12-16T12:00:00Z");

    private Event createEvent() {
        return new Event(
                null,
                1L,
                "Robotics Workshop",
                "Campus event",
                100,
                OPENS_AT,
                CLOSES_AT,
                STARTS_AT,
                ENDS_AT,
                CLOSES_AT
        );
    }

    @Test
    void shouldUpdateDraftEvent() {
        Event event = createEvent();

        event.update(
                "Updated Workshop",
                "Updated description",
                150,
                OPENS_AT,
                CLOSES_AT,
                STARTS_AT,
                ENDS_AT,
                CLOSES_AT
        );

        assertEquals("Updated Workshop", event.getTitle());
        assertEquals(150, event.getCapacity());
        assertEquals(EventStatus.DRAFT, event.getStatus());
    }

    @Test
    void shouldPublishDraftEvent() {
        Event event = createEvent();

        event.publish(OPENS_AT);

        assertEquals(
                EventStatus.PUBLISHED,
                event.getStatus()
        );
    }

    @Test
    void shouldRejectEditingPublishedEvent() {
        Event event = createEvent();

        event.publish(OPENS_AT);

        assertThrows(
                IllegalStateException.class,
                () -> event.update(
                        "Updated Event",
                        "Description",
                        150,
                        OPENS_AT,
                        CLOSES_AT,
                        STARTS_AT,
                        ENDS_AT,
                        CLOSES_AT
                )
        );
    }

    @Test
    void shouldRejectPublishingAtDeadline() {
        Event event = createEvent();

        assertThrows(
                IllegalStateException.class,
                () -> event.publish(CLOSES_AT)
        );
    }

    @Test
    void shouldCloseRegistrationAtDeadline() {
        Event event = createEvent();

        event.publish(OPENS_AT);

        assertFalse(
                event.closeRegistrationIfDue(
                        CLOSES_AT.minusSeconds(1)
                )
        );

        assertTrue(
                event.closeRegistrationIfDue(CLOSES_AT)
        );

        assertEquals(
                EventStatus.REGISTRATION_CLOSED,
                event.getStatus()
        );
    }

    @Test
    void shouldEnforceOwnershipAndStudentVisibility() {

        EventService service = new EventService(
                new InMemoryEventRepository()
        );

        Event event = service.createEvent(
                1L,
                "Robotics Workshop",
                "Campus event",
                100,
                OPENS_AT,
                CLOSES_AT,
                STARTS_AT,
                ENDS_AT,
                CLOSES_AT
        );

        assertTrue(
                service.getPublishedEvents(OPENS_AT)
                        .isEmpty()
        );

        var exception = assertThrows(
                org.springframework.web.server
                        .ResponseStatusException.class,
                () -> service.publishEvent(
                        event.getId(),
                        2L,
                        OPENS_AT
                )
        );

        assertEquals(
                403,
                exception.getStatusCode().value()
        );

        service.publishEvent(
                event.getId(),
                1L,
                OPENS_AT
        );

        assertEquals(
                1,
                service.getPublishedEvents(OPENS_AT).size()
        );

        assertTrue(
                service.getPublishedEvents(CLOSES_AT)
                        .isEmpty()
        );
    }
}
