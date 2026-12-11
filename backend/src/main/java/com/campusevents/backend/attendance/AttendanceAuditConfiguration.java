package com.campusevents.backend.attendance;

import com.campusevents.backend.audit.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Configuration
public class AttendanceAuditConfiguration {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AttendanceAuditConfiguration.class);

    @Bean
    @Profile("!postgres & !b17-db")
    public AttendanceAudit developmentAttendanceAudit(AuditLogService auditLogService) {
        return (organizerId, registrationId, oldStatus, newStatus, timestamp) -> {
            LOGGER.info(
                    "Attendance audit: actor={}, registration={}, oldStatus={}, newStatus={}, timestamp={}",
                    organizerId, registrationId, oldStatus, newStatus, timestamp
            );
            auditLogService.record(
                    organizerId, "ATTENDANCE_UPDATED", "REGISTRATION",
                    registrationId, oldStatus.name(), newStatus.name(), timestamp
            );
        };
    }

    @Bean
    @Profile({"postgres", "b17-db"})
    public AttendanceAudit postgresAttendanceAudit(AuditLogService auditLogService) {
        return (organizerId, registrationId, oldStatus, newStatus, timestamp) -> {
            if (!TransactionSynchronizationManager.isActualTransactionActive()) {
                throw new IllegalStateException("Attendance audit requires an active transaction.");
            }
            auditLogService.record(
                    organizerId, "ATTENDANCE_UPDATED", "REGISTRATION",
                    registrationId, oldStatus.name(), newStatus.name(), timestamp
            );
        };
    }
}