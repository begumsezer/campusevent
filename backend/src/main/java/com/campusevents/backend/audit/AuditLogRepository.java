package com.campusevents.backend.audit;

import java.util.List;

public interface AuditLogRepository {

    AuditLogEntry save(AuditLogEntry entry);

    List<AuditLogEntry> findAll();

    List<AuditLogEntry> findByEntity(String entityType, long entityId);
}