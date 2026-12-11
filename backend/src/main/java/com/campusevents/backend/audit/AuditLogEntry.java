package com.campusevents.backend.audit;

import java.time.Instant;

public record AuditLogEntry(
        Long id,
        Long actorId,
        String actionType,
        String entityType,
        long entityId,
        String oldState,
        String newState,
        Instant timestamp
) {
}