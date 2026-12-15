package com.campusevents.backend.event;

import com.campusevents.backend.audit.AuditLogService;
import com.campusevents.backend.notification.NotificationStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.time.ZoneOffset;

@Configuration
public class EventManagementEffectsConfiguration {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    EventManagementEffectsConfiguration.class
            );

    @Bean
    @Profile("!postgres & !b17-db")
    public EventManagementEffects developmentEventManagementEffects(AuditLogService auditLogService) {

        return new EventManagementEffects() {

            @Override
            public void recordAudit(
                    long actorId,
                    String entityType,
                    long entityId,
                    String oldState,
                    String newState,
                    Instant timestamp) {

                LOGGER.info(
                        "Event audit: actor={}, entityType={}, "
                                + "entityId={}, oldState={}, "
                                + "newState={}, timestamp={}",
                        actorId,
                        entityType,
                        entityId,
                        oldState,
                        newState,
                        timestamp
                );

                auditLogService.record(
                        actorId,
                        resolveActionType(newState),
                        entityType,
                        entityId,
                        oldState,
                        newState,
                        timestamp
                );
            }

            @Override
            public void notifyCancellation(
                    long studentId,
                    long eventId,
                    String eventTitle,
                    Instant timestamp) {

                LOGGER.info(
                        "Cancellation notification: "
                                + "recipient={}, event={}, "
                                + "title={}, timestamp={}",
                        studentId,
                        eventId,
                        eventTitle,
                        timestamp
                );
            }
        };
    }

    @Bean
    @Profile({"postgres", "b17-db"})
    public EventManagementEffects postgresEventManagementEffects(
            JdbcTemplate jdbcTemplate,
            ObjectProvider<NotificationStore> notificationStores,
            AuditLogService auditLogService) {

        return new EventManagementEffects() {

            @Override
            public void recordAudit(
                    long actorId,
                    String entityType,
                    long entityId,
                    String oldState,
                    String newState,
                    Instant timestamp) {

                requireTransaction();

                auditLogService.record(
                        actorId,
                        resolveActionType(newState),
                        entityType,
                        entityId,
                        oldState,
                        newState,
                        timestamp
                );
            }

            @Override
            public void notifyCancellation(
                    long studentId,
                    long eventId,
                    String eventTitle,
                    Instant timestamp) {

                requireTransaction();

                String message =
                        "Event \"" + eventTitle
                                + "\" (ID: " + eventId
                                + ") has been cancelled.";

                NotificationStore notifications = notificationStores.getIfAvailable();
                if (notifications != null) {
                    notifications.record(studentId, "EVENT_CANCELLED", message);
                    return;
                }

                jdbcTemplate.update(
                        """
                        INSERT INTO notifications (
                            recipient_id,
                            type,
                            message,
                            created_at,
                            read
                        )
                        VALUES (?, ?, ?, ?, ?)
                        """,
                        studentId,
                        "EVENT_CANCELLED",
                        message,
                        timestamp.atOffset(ZoneOffset.UTC),
                        false
                );
            }

            private void requireTransaction() {

                if (!TransactionSynchronizationManager
                        .isActualTransactionActive()) {

                    throw new IllegalStateException(
                            "Event management effects require an active transaction."
                    );
                }
            }
        };
    }

    private static String resolveActionType(String newState) {
        if (newState != null && newState.startsWith("CAPACITY:")) {
            return "EVENT_CAPACITY_CHANGED";
        }
        if ("CANCELLED".equals(newState)) {
            return "EVENT_CANCELLED";
        }
        return "EVENT_STATE_CHANGED";
    }
}