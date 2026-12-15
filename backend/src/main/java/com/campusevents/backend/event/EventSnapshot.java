package com.campusevents.backend.event;

import java.time.Instant;

public record EventSnapshot(
		Long id,
		int capacity,
		EventStatus status,
		Instant registrationOpensAt,
		Instant registrationClosesAt,
		Instant cancellationDeadline,
		Instant startsAt,
		String reservedGroup,
		int reservedCapacity,
		Instant reservationReleaseAt) {

	public EventSnapshot(
			Long id,
			int capacity,
			EventStatus status,
			Instant registrationOpensAt,
			Instant registrationClosesAt,
			Instant cancellationDeadline,
			Instant startsAt) {
		this(id, capacity, status, registrationOpensAt, registrationClosesAt, cancellationDeadline, startsAt,
				null, 0, null);
	}

	public boolean hasReservedCapacity() {
		return reservedGroup != null && !reservedGroup.isBlank() && reservedCapacity > 0 && reservationReleaseAt != null;
	}
}