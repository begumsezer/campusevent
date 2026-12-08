

package com.campusevents.backend.event;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventCompletionTest {

    private static final Instant START =
            Instant.parse("2026-12-10T12:00:00Z");

    private static final Instant END =
            START.plusSeconds(7200);

    private Event createEvent() {

        return new Event(
                null,
                1L,
                "Campus Workshop",
                "Lifecycle verification",
                100,
                START.minusSeconds(7200),
                START.minusSeconds(3600),
                START,
                END,
                START.minusSeconds(3600)
        );
    }

    @Test
    void shouldNotCompleteBeforeEventEnds() {

        Event event = createEvent();

        event.publish(START.minusSeconds(7200));
        event.closeRegistrationIfDue(START);

        assertFalse(
                event.completeIfDue(END.minusSeconds(1))
        );

        assertEquals(
                EventStatus.REGISTRATION_CLOSED,
                event.getStatus()
        );
    }

    @Test
    void shouldCompleteExactlyAtEventEnd() {

        Event event = createEvent();

        event.publish(START.minusSeconds(7200));
        event.closeRegistrationIfDue(START);

        assertTrue(event.completeIfDue(END));

        assertEquals(
                EventStatus.COMPLETED,
                event.getStatus()
        );
    }

    @Test
    void shouldNotAutomaticallyCompleteDraftEvent() {

        Event event = createEvent();

        assertFalse(
                event.completeIfDue(END.plusSeconds(1))
        );

        assertEquals(
                EventStatus.DRAFT,
                event.getStatus()
        );
    }

    @Test
    void shouldCompleteEventThroughLifecycleService() {

        InMemoryEventRepository repository =
                new InMemoryEventRepository();

        EventService service =
                new EventService(repository);

        Event event = createEvent();

        event.publish(START.minusSeconds(7200));
        repository.save(event);

        service.closeExpiredRegistrations(END);

        assertEquals(
                EventStatus.COMPLETED,
                repository.findById(event.getId())
                        .orElseThrow()
                        .getStatus()
        );
    }
}
