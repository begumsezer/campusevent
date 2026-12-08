
package com.campusevents.backend.attendance;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneOffset;

@Configuration
public class AttendanceAuditConfiguration {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    AttendanceAuditConfiguration.class
            );

    @Bean
    @Profile("!postgres")
    public AttendanceAudit developmentAttendanceAudit() {

        return (
                organizerId,
                registrationId,
                oldStatus,
                newStatus,
                timestamp
        ) -> LOGGER.info(
                "Attendance audit: actor={}, registration={}, "
                        + "oldStatus={}, newStatus={}, timestamp={}",
                organizerId,
                registrationId,
                oldStatus,
                newStatus,
                timestamp
        );
    }

    @Bean
    @Profile("postgres")
    public AttendanceAudit postgresAttendanceAudit(
            JdbcTemplate jdbcTemplate) {

        return (
                organizerId,
                registrationId,
                oldStatus,
                newStatus,
                timestamp
        ) -> {

            if (!TransactionSynchronizationManager
                    .isActualTransactionActive()) {

                throw new IllegalStateException(
                        "Attendance audit requires an active transaction."
                );
            }

            jdbcTemplate.update(
                    """
                    INSERT INTO audit_entries (
                        actor_id,
                        entity_type,
                        entity_id,
                        old_state,
                        new_state,
                        timestamp
                    )
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    organizerId,
                    "REGISTRATION",
                    registrationId,
                    oldStatus.name(),
                    newStatus.name(),
                    timestamp.atOffset(ZoneOffset.UTC)
            );
        };
    }
}
