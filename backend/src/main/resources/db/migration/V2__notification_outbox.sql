CREATE TABLE notification_outbox (
    notification_id BIGINT PRIMARY KEY REFERENCES notifications(id),
    delivered_at TIMESTAMPTZ
);

CREATE INDEX idx_pending_notification_outbox ON notification_outbox (notification_id)
    WHERE delivered_at IS NULL;
