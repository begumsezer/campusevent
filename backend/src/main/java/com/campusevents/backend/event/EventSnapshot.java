package com.campusevents.backend.event;

import java.time.Instant;

public record EventSnapshot(
		Long id,
		int capacity,
		EventStatus status,
		Instant registrationOpensAt,
		Instant registrationClosesAt,
		Instant cancellationDeadline,
		Instant startsAt) {
}
