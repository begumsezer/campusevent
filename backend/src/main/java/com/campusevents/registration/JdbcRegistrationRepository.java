package com.campusevents.registration;

import java.sql.ResultSet;
import java.sql.SQLException;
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
public class JdbcRegistrationRepository implements RegistrationRepository {
    private static final String SELECT = "SELECT id, event_id, student_id, status, joined_at FROM registrations";
    private final JdbcClient jdbc;

    public JdbcRegistrationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Registration> findByEventId(long eventId) {
        return jdbc.sql(SELECT + " WHERE event_id = :eventId").param("eventId", eventId).query(this::map).list();
    }

    @Override
    public List<Registration> findByStudentId(long studentId) {
        return jdbc.sql(SELECT + " WHERE student_id = :studentId").param("studentId", studentId).query(this::map).list();
    }

    @Override
    public Optional<Registration> findById(long id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(this::map).optional();
    }

    @Override
    public Registration save(Registration registration) {
        if (registration.id() != null) {
            updateStatuses(List.of(registration));
            return registration;
        }
        long id = jdbc.sql("""
                INSERT INTO registrations(event_id, student_id, status, joined_at)
                VALUES (:eventId, :studentId, :status, :joinedAt) RETURNING id
                """).param("eventId", registration.eventId()).param("studentId", registration.studentId())
                .param("status", registration.status().name())
                .param("joinedAt", registration.joinedAt().atOffset(ZoneOffset.UTC)).query(Long.class).single();
        return registration.withId(id);
    }

    @Override
    public void updateStatuses(List<Registration> changes) {
        for (Registration change : changes) {
            int updated = jdbc.sql("""
                    UPDATE registrations SET status = :status, waitlist_position = NULL WHERE id = :id
                    """).param("status", change.status().name()).param("id", change.id()).update();
            if (updated != 1) throw new IllegalStateException("Registration disappeared during update.");
        }
    }

    public void lockEvent(long eventId) {
        jdbc.sql("SELECT id FROM events WHERE id = :id FOR UPDATE")
                .param("id", eventId).query(Long.class).optional();
    }

    private Registration map(ResultSet row, int index) throws SQLException {
        return new Registration(row.getLong("id"), row.getLong("event_id"), row.getLong("student_id"),
                RegistrationStatus.valueOf(row.getString("status")),
                row.getObject("joined_at", OffsetDateTime.class).toInstant());
    }
}
