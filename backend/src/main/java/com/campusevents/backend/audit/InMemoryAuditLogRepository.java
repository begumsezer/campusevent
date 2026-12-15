package com.campusevents.backend.audit;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("!postgres & !b17-db")
public class InMemoryAuditLogRepository implements AuditLogRepository {

    private static final Comparator<AuditLogEntry> NEWEST_FIRST =
            Comparator.comparing(AuditLogEntry::timestamp).reversed()
                    .thenComparing(Comparator.comparing(AuditLogEntry::id).reversed());

    private final List<AuditLogEntry> entries = new CopyOnWriteArrayList<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public AuditLogEntry save(AuditLogEntry entry) {
        long id = entry.id() != null ? entry.id() : sequence.incrementAndGet();
        AuditLogEntry stored = new AuditLogEntry(
                id,
                entry.actorId(),
                entry.actionType(),
                entry.entityType(),
                entry.entityId(),
                entry.oldState(),
                entry.newState(),
                entry.timestamp()
        );
        entries.add(stored);
        return stored;
    }

    @Override
    public List<AuditLogEntry> findAll() {
        return entries.stream().sorted(NEWEST_FIRST).toList();
    }

    @Override
    public List<AuditLogEntry> findByEntity(String entityType, long entityId) {
        return entries.stream()
                .filter(e -> e.entityType().equals(entityType) && e.entityId() == entityId)
                .sorted(NEWEST_FIRST)
                .toList();
    }
}