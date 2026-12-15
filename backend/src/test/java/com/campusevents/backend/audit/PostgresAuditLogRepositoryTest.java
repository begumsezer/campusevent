package com.campusevents.backend.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("postgres")
@Transactional
class PostgresAuditLogRepositoryTest {

    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void persistsAndQueriesAuditEntriesInPostgres() {
        Long actorId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password_hash, full_name, role, active)
                VALUES (?, 'hash', 'Audit Admin', 'ADMIN', TRUE)
                RETURNING id
                """,
                Long.class,
                "audit-" + UUID.randomUUID() + "@mcbu.edu.tr"
        );

        Instant now = Instant.parse("2026-12-10T12:00:00Z");
        AuditLogEntry saved = auditLogRepository.save(new AuditLogEntry(
                null, actorId, "EVENT_PUBLISHED", "EVENT", 777L, "DRAFT", "PUBLISHED", now));

        assertThat(saved.id()).isNotNull();

        var found = auditLogRepository.findByEntity("EVENT", 777L);
        assertThat(found).hasSize(1);
        assertThat(found.getFirst().id()).isEqualTo(saved.id());
        assertThat(found.getFirst().actorId()).isEqualTo(actorId);
        assertThat(found.getFirst().actionType()).isEqualTo("EVENT_PUBLISHED");
        assertThat(found.getFirst().oldState()).isEqualTo("DRAFT");
        assertThat(found.getFirst().newState()).isEqualTo("PUBLISHED");
        assertThat(found.getFirst().timestamp()).isEqualTo(now);
    }
}