package com.campusevents.backend.event;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Repository
@Profile({"postgres", "b17-db"})
public class PostgresEventRepository
        implements EventRepository {

    private final JdbcTemplate jdbcTemplate;

    public PostgresEventRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_EVENTS = """
            SELECT id,
                   organizer_id,
                   title,
                   description,
                   capacity,
                   status,
                   registration_opens_at,
                   registration_closes_at,
                   starts_at,
                   ends_at,
                   cancellation_deadline,
                   reserved_group,
                   reserved_capacity,
                   reservation_release_at
            FROM events
            """;

    private static final RowMapper<Event> EVENT_ROW_MAPPER =
            (rs, rowNum) -> {
                OffsetDateTime releaseAt = rs.getObject(
                        "reservation_release_at",
                        OffsetDateTime.class
                );
                return Event.restore(
                        rs.getLong("id"),
                        rs.getLong("organizer_id"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getInt("capacity"),
                        rs.getObject(
                                "registration_opens_at",
                                OffsetDateTime.class
                        ).toInstant(),
                        rs.getObject(
                                "registration_closes_at",
                                OffsetDateTime.class
                        ).toInstant(),
                        rs.getObject(
                                "starts_at",
                                OffsetDateTime.class
                        ).toInstant(),
                        rs.getObject(
                                "ends_at",
                                OffsetDateTime.class
                        ).toInstant(),
                        rs.getObject(
                                "cancellation_deadline",
                                OffsetDateTime.class
                        ).toInstant(),
                        EventStatus.valueOf(
                                rs.getString("status")
                        ),
                        rs.getString("reserved_group"),
                        rs.getInt("reserved_capacity"),
                        releaseAt == null ? null : releaseAt.toInstant()
                );
            };

    @Override
    public Event save(Event event) {

        if (event.getId() == null) {
            return insert(event);
        }

        return update(event);
    }

    private Event insert(Event event) {

        String sql = """
                INSERT INTO events (
                    organizer_id,
                    title,
                    description,
                    capacity,
                    status,
                    registration_opens_at,
                    registration_closes_at,
                    starts_at,
                    ends_at,
                    cancellation_deadline,
                    reserved_group,
                    reserved_capacity,
                    reservation_release_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        Long id = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                event.getOrganizerId(),
                event.getTitle(),
                event.getDescription(),
                event.getCapacity(),
                event.getStatus().name(),
                event.getRegistrationOpensAt()
                        .atOffset(ZoneOffset.UTC),
                event.getRegistrationClosesAt()
                        .atOffset(ZoneOffset.UTC),
                event.getStartsAt()
                        .atOffset(ZoneOffset.UTC),
                event.getEndsAt()
                        .atOffset(ZoneOffset.UTC),
                event.getCancellationDeadline()
                        .atOffset(ZoneOffset.UTC),
                event.getReservedGroup(),
                event.getReservedCapacity(),
                toOffsetDateTime(event.getReservationReleaseAt())
        );

        if (id == null) {
            throw new IllegalStateException(
                    "Failed to generate event ID."
            );
        }

        event.setId(id);

        return event;
    }

    private Event update(Event event) {

        String sql = """
                UPDATE events
                SET title = ?,
                    description = ?,
                    capacity = ?,
                    status = ?,
                    registration_opens_at = ?,
                    registration_closes_at = ?,
                    starts_at = ?,
                    ends_at = ?,
                    cancellation_deadline = ?,
                    reserved_group = ?,
                    reserved_capacity = ?,
                    reservation_release_at = ?
                WHERE id = ?
                """;

        int updatedRows = jdbcTemplate.update(
                sql,
                event.getTitle(),
                event.getDescription(),
                event.getCapacity(),
                event.getStatus().name(),
                event.getRegistrationOpensAt()
                        .atOffset(ZoneOffset.UTC),
                event.getRegistrationClosesAt()
                        .atOffset(ZoneOffset.UTC),
                event.getStartsAt()
                        .atOffset(ZoneOffset.UTC),
                event.getEndsAt()
                        .atOffset(ZoneOffset.UTC),
                event.getCancellationDeadline()
                        .atOffset(ZoneOffset.UTC),
                event.getReservedGroup(),
                event.getReservedCapacity(),
                toOffsetDateTime(event.getReservationReleaseAt()),
                event.getId()
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Event could not be updated."
            );
        }

        return event;
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    @Override
    public Optional<Event> findById(Long id) {

        if (id == null) {
            return Optional.empty();
        }

        return jdbcTemplate.query(
                SELECT_EVENTS + " WHERE id = ?",
                EVENT_ROW_MAPPER,
                id
        ).stream().findFirst();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Event> findByIdForUpdate(Long id) {

        if (id == null) {
            return Optional.empty();
        }

        return jdbcTemplate.query(
                SELECT_EVENTS
                        + " WHERE id = ? FOR UPDATE",
                EVENT_ROW_MAPPER,
                id
        ).stream().findFirst();
    }

    @Override
    public List<Event> findAll() {

        return jdbcTemplate.query(
                SELECT_EVENTS + " ORDER BY id",
                EVENT_ROW_MAPPER
        );
    }

    @Override
    public List<Event> findByOrganizerId(
            Long organizerId) {

        if (organizerId == null) {
            return List.of();
        }

        return jdbcTemplate.query(
                SELECT_EVENTS
                        + " WHERE organizer_id = ? ORDER BY id",
                EVENT_ROW_MAPPER,
                organizerId
        );
    }
}