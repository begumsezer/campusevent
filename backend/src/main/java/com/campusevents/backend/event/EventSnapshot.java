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
		Instant endsAt,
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
				null, null, 0, null);
	}

	public EventSnapshot(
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
		this(id, capacity, status, registrationOpensAt, registrationClosesAt, cancellationDeadline, startsAt,
				null, reservedGroup, reservedCapacity, reservationReleaseAt);
	}

	public boolean hasReservedCapacity() {
		return reservedGroup != null && !reservedGroup.isBlank() && reservedCapacity > 0 && reservationReleaseAt != null;
	}

	public boolean overlapsWith(EventSnapshot other) {
		if (other == null || this.startsAt == null || this.endsAt == null
				|| other.startsAt == null || other.endsAt == null) {
			return false;
		}
		return this.startsAt.isBefore(other.endsAt) && this.endsAt.isAfter(other.startsAt);
	}
}