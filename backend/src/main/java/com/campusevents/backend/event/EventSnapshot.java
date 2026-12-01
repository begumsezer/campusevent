package com.campusevents.backend.event;

import java.time.Instant;
import java.util.UUID;

public record EventSnapshot(
		UUID id,
		int capacity,
		EventStatus status,
		Instant registrationOpensAt,
		Instant registrationClosesAt) {
}
