package com.campusevents.backend.event;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@Primary
@Profile("b17-db")
public class JdbcEventRepository implements EventRepository {
    private static final String SELECT = """
            SELECT id, organizer_id, title, description, capacity, status, registration_opens_at,
                registration_closes_at, cancellation_deadline, starts_at, ends_at FROM events
            """;
    private final JdbcClient jdbc;

    public JdbcEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Event save(Event event) {
        String sql = event.getId() == null ? """
                INSERT INTO events(organizer_id, title, description, capacity, status, registration_opens_at,
                    registration_closes_at, cancellation_deadline, starts_at, ends_at)
                VALUES (:organizer, :title, :description, :capacity, :status, :opens, :closes, :deadline, :starts, :ends)
                RETURNING id
                """ : """
                UPDATE events SET organizer_id = :organizer, title = :title, description = :description,
                    capacity = :capacity, status = :status, registration_opens_at = :opens,
                    registration_closes_at = :closes, cancellation_deadline = :deadline, starts_at = :starts,
                    ends_at = :ends WHERE id = :id RETURNING id
                """;
        var statement = jdbc.sql(sql).param("organizer", event.getOrganizerId()).param("title", event.getTitle())
                .param("description", event.getDescription()).param("capacity", event.getCapacity())
                .param("status", event.getStatus().name()).param("opens", utc(event.getRegistrationOpensAt()))
                .param("closes", utc(event.getRegistrationClosesAt())).param("deadline", utc(event.getCancellationDeadline()))
                .param("starts", utc(event.getStartsAt())).param("ends", utc(event.getEndsAt()));
        if (event.getId() != null) statement.param("id", event.getId());
        event.setId(statement.query(Long.class).single());
        return event;
    }

    @Override
    public Optional<Event> findById(Long id) {
        if (id == null) return Optional.empty();
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(this::map).optional();
    }

    @Override
    public List<Event> findAll() {
        return jdbc.sql(SELECT).query(this::map).list();
    }

    @Override
    public List<Event> findByOrganizerId(Long organizerId) {
        return jdbc.sql(SELECT + " WHERE organizer_id = :id").param("id", organizerId).query(this::map).list();
    }

    @Override
    public void closeExpiredRegistrations(Instant now) {
        jdbc.sql("""
                UPDATE events SET status = 'REGISTRATION_CLOSED'
                WHERE status = 'PUBLISHED' AND registration_closes_at <= :now
                """).param("now", utc(now)).update();
    }

    private Event map(ResultSet row, int index) throws SQLException {
        return new Event(row.getLong("id"), row.getLong("organizer_id"), row.getString("title"),
                row.getString("description"), row.getInt("capacity"), instant(row, "registration_opens_at"),
                instant(row, "registration_closes_at"), instant(row, "starts_at"), instant(row, "ends_at"),
                instant(row, "cancellation_deadline"), EventStatus.valueOf(row.getString("status")));
    }

    private static Instant instant(ResultSet row, String column) throws SQLException {
        return row.getObject(column, OffsetDateTime.class).toInstant();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
