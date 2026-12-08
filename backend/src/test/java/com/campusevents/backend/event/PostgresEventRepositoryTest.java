

package com.campusevents.backend.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("postgres")
@Transactional
class PostgresEventRepositoryTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long organizerId;
    private Instant now;

    @BeforeEach
    void setUp() {

        now = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        organizerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (
                    email,
                    password_hash,
                    full_name,
                    role,
                    active
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID() + "@example.test",
                "test-only-placeholder",
                "Test Organizer",
                "ORGANIZER",
                true
        );
    }

    private Event createEvent() {

        return eventService.createEvent(
                organizerId,
                "PostgreSQL Workshop",
                "Persistence verification",
                100,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.plusSeconds(3600)
        );
    }

    @Test
    void shouldPersistAndRetrieveEvent() {

        Event created = createEvent();

        Event stored = eventRepository
                .findById(created.getId())
                .orElseThrow();

        assertNotNull(created.getId());
        assertEquals(organizerId, stored.getOrganizerId());
        assertEquals("PostgreSQL Workshop", stored.getTitle());
        assertEquals(100, stored.getCapacity());
        assertEquals(EventStatus.DRAFT, stored.getStatus());
        assertEquals(
                created.getRegistrationOpensAt(),
                stored.getRegistrationOpensAt()
        );
    }

    @Test
    void shouldPreservePublishedEventStatus() {

        Event event = createEvent();

        eventService.publishEvent(
                event.getId(),
                organizerId,
                now
        );

        Event stored = eventRepository
                .findById(event.getId())
                .orElseThrow();

        assertEquals(
                EventStatus.PUBLISHED,
                stored.getStatus()
        );
    }

    @Test
    void shouldRetrieveEventsByOrganizer() {

        Event event = createEvent();

        assertTrue(
                eventRepository
                        .findByOrganizerId(organizerId)
                        .stream()
                        .anyMatch(stored ->
                                stored.getId().equals(event.getId()))
        );
    }

    @Test
    void shouldRetrieveEventWithRowLock() {

        Event event = createEvent();

        Event locked = eventRepository
                .findByIdForUpdate(event.getId())
                .orElseThrow();

        assertEquals(event.getId(), locked.getId());
        assertEquals(event.getCapacity(), locked.getCapacity());
    }
}
