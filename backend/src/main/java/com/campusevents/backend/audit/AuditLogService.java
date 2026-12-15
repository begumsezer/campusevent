package com.campusevents.backend.audit;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private static final int MAX_STATE_LENGTH = 255;

    private final AuditLogRepository repository;
    private final Clock clock;

    public AuditLogService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public AuditLogEntry record(
            Long actorId,
            String actionType,
            String entityType,
            long entityId,
            String oldState,
            String newState) {
        return record(actorId, actionType, entityType, entityId, oldState, newState, clock.instant());
    }

    public AuditLogEntry record(
            Long actorId,
            String actionType,
            String entityType,
            long entityId,
            String oldState,
            String newState,
            Instant timestamp) {
        AuditLogEntry entry = new AuditLogEntry(
                null,
                actorId,
                actionType,
                entityType,
                entityId,
                sanitize(oldState),
                sanitize(newState),
                timestamp != null ? timestamp : clock.instant()
        );
        return repository.save(entry);
    }

    public List<AuditLogEntry> findLogs(String entityType, Long entityId) {
        if (entityType != null && !entityType.isBlank() && entityId != null) {
            return repository.findByEntity(entityType.trim().toUpperCase(), entityId);
        }
        return repository.findAll();
    }

    private String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= MAX_STATE_LENGTH) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_STATE_LENGTH);
    }
}