package com.campusevents.backend.notification;

import java.time.Instant;

public record StudentNotification(long id, String type, String message, Instant createdAt, boolean read) {
}
