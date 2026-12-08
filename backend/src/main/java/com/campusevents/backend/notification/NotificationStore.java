package com.campusevents.backend.notification;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("b17-db")
public class NotificationStore {
    private final JdbcClient jdbc;

    public NotificationStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<StudentNotification> findByStudentEmail(String email) {
        return jdbc.sql("""
                SELECT n.id, n.type, n.message, n.created_at, n.read
                FROM notifications n JOIN users u ON u.id = n.recipient_id
                WHERE lower(u.email) = lower(:email) AND u.active = true AND u.role = 'STUDENT'
                ORDER BY n.created_at DESC, n.id DESC
                """).param("email", email).query((row, index) -> new StudentNotification(
                        row.getLong("id"), row.getString("type"), row.getString("message"),
                        row.getObject("created_at", OffsetDateTime.class).toInstant(), row.getBoolean("read"))).list();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(long studentId, String type, String message) {
        long id = jdbc.sql("""
                INSERT INTO notifications(recipient_id, type, message)
                VALUES (:studentId, :type, :message) RETURNING id
                """).param("studentId", studentId).param("type", type).param("message", message)
                .query(Long.class).single();
        jdbc.sql("INSERT INTO notification_outbox(notification_id) VALUES (:id)")
                .param("id", id).update();
    }
}
