package com.campusevents.backend.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("b17-db")
public class NotificationOutbox {
    private static final Logger log = LoggerFactory.getLogger(NotificationOutbox.class);
    private final JdbcClient jdbc;

    public NotificationOutbox(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelayString = "${campus.outbox.delay-ms:5000}")
    @Transactional
    public void deliver() {
        var pending = jdbc.sql("""
                SELECT o.notification_id, n.type FROM notification_outbox o
                JOIN notifications n ON n.id = o.notification_id
                WHERE o.delivered_at IS NULL ORDER BY o.notification_id
                LIMIT 50 FOR UPDATE OF o SKIP LOCKED
                """).query((row, index) -> new Delivery(row.getLong("notification_id"), row.getString("type"))).list();
        for (Delivery delivery : pending) {
            log.info("Simulated notification email: notificationId={}, type={}", delivery.id(), delivery.type());
            jdbc.sql("UPDATE notification_outbox SET delivered_at = now() WHERE notification_id = :id")
                    .param("id", delivery.id()).update();
        }
    }

    private record Delivery(long id, String type) {
    }
}
