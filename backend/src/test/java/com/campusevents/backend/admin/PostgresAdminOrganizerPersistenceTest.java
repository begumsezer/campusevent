package com.campusevents.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.campusevents.backend.audit.AuditLogRepository;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

@SpringBootTest
@ActiveProfiles("postgres")
@Transactional
class PostgresAdminOrganizerPersistenceTest {

    @Autowired private UserRepository userRepository;
    @Autowired private AdminOrganizerService adminOrganizerService;
    @Autowired private AuditLogRepository auditLogRepository;

    @Test
    void persistsOrganizerDeactivationAndAuditRecordInPostgres() {
        User admin = userRepository.save(new User(
                null, "pg-admin-" + UUID.randomUUID() + "@mcbu.edu.tr", "hash", "PG Admin", Role.ADMIN, true));
        User organizer = userRepository.save(new User(
                null, "pg-org-" + UUID.randomUUID() + "@mcbu.edu.tr", "hash", "PG Org", Role.ORGANIZER, true));

        OrganizerAccountResponse updated =
                adminOrganizerService.updateOrganizerStatus(admin.getId(), organizer.getId(), false);

        assertThat(updated.active()).isFalse();
        assertThat(userRepository.findById(organizer.getId())).get()
                .extracting(User::isActive)
                .isEqualTo(false);

        assertThat(auditLogRepository.findByEntity("USER", organizer.getId())).anySatisfy(entry -> {
            assertThat(entry.actorId()).isEqualTo(admin.getId());
            assertThat(entry.actionType()).isEqualTo("ORGANIZER_DEACTIVATED");
            assertThat(entry.oldState()).isEqualTo("ACTIVE");
            assertThat(entry.newState()).isEqualTo("INACTIVE");
        });
    }
}