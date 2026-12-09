package com.campusevents.backend.registration;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;

import org.testcontainers.containers.PostgreSQLContainer;

abstract class PostgresRegistrationTestSupport {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected EventService eventService;

    protected void deleteAll() {
        jdbc.update("DELETE FROM registrations");
        jdbc.update("DELETE FROM notifications");
        jdbc.update("DELETE FROM audit_entries");
        jdbc.update("DELETE FROM events");
        jdbc.update("DELETE FROM users");
    }

    protected long insertUser(String email, String role, String fullName) {
        Long id = jdbc.queryForObject("""
                INSERT INTO users (email, password_hash, full_name, role, active)
                VALUES (?, ?, ?, ?, TRUE)
                RETURNING id
                """, Long.class, email, "test-only-placeholder", fullName, role);
        if (id == null) {
            throw new IllegalStateException("Failed to store the user.");
        }
        return id;
    }

    protected long insertUser(String role, String fullName) {
        return insertUser(UUID.randomUUID() + "@example.test", role, fullName);
    }

    protected Event publishOpenEvent(long organizerId, String title, int capacity) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Event event = eventService.createEvent(
                organizerId,
                title,
                "Persistence verification",
                capacity,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.plusSeconds(3600));
        return eventService.publishEvent(event.getId(), organizerId, now);
    }

    protected void closeRegistrationWindow(long eventId) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("""
                UPDATE events
                SET registration_closes_at = ?,
                    starts_at = ?,
                    ends_at = ?,
                    cancellation_deadline = ?
                WHERE id = ?
                """,
                now.minusSeconds(120).atOffset(ZoneOffset.UTC),
                now.plusSeconds(3600).atOffset(ZoneOffset.UTC),
                now.plusSeconds(7200).atOffset(ZoneOffset.UTC),
                now.plusSeconds(1800).atOffset(ZoneOffset.UTC),
                eventId);
    }

    protected long countByStatus(long eventId, String status) {
        Long count = jdbc.queryForObject(
                "SELECT count(*) FROM registrations WHERE event_id = ? AND status = ?",
                Long.class, eventId, status);
        return count == null ? 0 : count;
    }
}
