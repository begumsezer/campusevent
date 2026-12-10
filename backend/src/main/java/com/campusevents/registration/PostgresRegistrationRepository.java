package com.campusevents.registration;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
public class PostgresRegistrationRepository implements RegistrationRepository {

    private final JdbcTemplate jdbcTemplate;

    public PostgresRegistrationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<Registration> REGISTRATION_ROW_MAPPER = (rs, rowNum) -> new Registration(
            rs.getLong("id"),
            rs.getLong("event_id"),
            rs.getLong("student_id"),
            RegistrationStatus.valueOf(rs.getString("status")),
            rs.getObject("joined_at", OffsetDateTime.class).toInstant()
    );

    @Override
    public List<Registration> findByEventId(long eventId) {
        return jdbcTemplate.query("""
                SELECT id, event_id, student_id, status, joined_at
                FROM registrations
                WHERE event_id = ?
                ORDER BY id
                """, REGISTRATION_ROW_MAPPER, eventId);
    }

    @Override
    public List<Registration> findByStudentId(long studentId) {
        return jdbcTemplate.query("""
                SELECT id, event_id, student_id, status, joined_at
                FROM registrations
                WHERE student_id = ?
                ORDER BY id
                """, REGISTRATION_ROW_MAPPER, studentId);
    }

    @Override
    public Optional<Registration> findById(long id) {
        return jdbcTemplate.query("""
                SELECT id, event_id, student_id, status, joined_at
                FROM registrations
                WHERE id = ?
                """, REGISTRATION_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public void updateStatuses(List<Registration> changes) {
        for (Registration change : changes) {
            int updatedRows = jdbcTemplate.update("""
                    UPDATE registrations
                    SET status = ?, waitlist_position = NULL
                    WHERE id = ?
                    """,
                    change.status().name(),
                    change.id());
            if (updatedRows != 1) {
                throw new IllegalStateException("Registration could not be updated.");
            }
        }
    }

    @Override
    public Registration save(Registration registration) {
        try {
            if (registration.id() == null) {
                return insert(registration);
            }
            return update(registration);
        } catch (DuplicateKeyException alreadyStored) {
            throw new DuplicateRegistrationException(registration.eventId(), registration.studentId());
        }
    }

    private Registration insert(Registration registration) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO registrations (event_id, student_id, status, joined_at)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, Long.class,
                registration.eventId(),
                registration.studentId(),
                registration.status().name(),
                registration.joinedAt().atOffset(ZoneOffset.UTC));
        if (id == null) {
            throw new IllegalStateException("Failed to store the registration.");
        }
        return registration.withId(id);
    }

    private Registration update(Registration registration) {
        int updatedRows = jdbcTemplate.update("""
                UPDATE registrations
                SET event_id = ?, student_id = ?, status = ?, joined_at = ?
                WHERE id = ?
                """,
                registration.eventId(),
                registration.studentId(),
                registration.status().name(),
                registration.joinedAt().atOffset(ZoneOffset.UTC),
                registration.id());
        if (updatedRows != 1) {
            throw new IllegalStateException("Registration could not be updated.");
        }
        return registration;
    }
}
