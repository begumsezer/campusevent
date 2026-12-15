package com.campusevents.backend.audit;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Profile({"postgres", "b17-db"})
public class PostgresAuditLogRepository implements AuditLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public PostgresAuditLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public AuditLogEntry save(AuditLogEntry entry) {
        Long id = jdbcTemplate.queryForObject(
                """
                INSERT INTO audit_entries (
                    actor_id,
                    action_type,
                    entity_type,
                    entity_id,
                    old_state,
                    new_state,
                    timestamp
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                entry.actorId(),
                entry.actionType(),
                entry.entityType(),
                entry.entityId(),
                entry.oldState(),
                entry.newState(),
                entry.timestamp().atOffset(ZoneOffset.UTC)
        );
        return new AuditLogEntry(
                id,
                entry.actorId(),
                entry.actionType(),
                entry.entityType(),
                entry.entityId(),
                entry.oldState(),
                entry.newState(),
                entry.timestamp()
        );
    }

    @Override
    public List<AuditLogEntry> findAll() {
        return jdbcTemplate.query(
                """
                SELECT id, actor_id, action_type, entity_type, entity_id, old_state, new_state, timestamp
                FROM audit_entries
                ORDER BY timestamp DESC, id DESC
                """,
                this::mapRow
        );
    }

    @Override
    public List<AuditLogEntry> findByEntity(String entityType, long entityId) {
        return jdbcTemplate.query(
                """
                SELECT id, actor_id, action_type, entity_type, entity_id, old_state, new_state, timestamp
                FROM audit_entries
                WHERE entity_type = ? AND entity_id = ?
                ORDER BY timestamp DESC, id DESC
                """,
                this::mapRow,
                entityType,
                entityId
        );
    }

    private AuditLogEntry mapRow(ResultSet rs, int rowNum) throws SQLException {
        long actorVal = rs.getLong("actor_id");
        Long actorId = rs.wasNull() ? null : actorVal;
        return new AuditLogEntry(
                rs.getLong("id"),
                actorId,
                rs.getString("action_type"),
                rs.getString("entity_type"),
                rs.getLong("entity_id"),
                rs.getString("old_state"),
                rs.getString("new_state"),
                rs.getObject("timestamp", OffsetDateTime.class).toInstant()
        );
    }
}