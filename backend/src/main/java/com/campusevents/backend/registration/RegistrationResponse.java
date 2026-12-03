package com.campusevents.backend.registration;

import java.time.Instant;

import com.campusevents.registration.RegistrationStatus;

public record RegistrationResponse(
		Long id,
		long eventId,
		long studentId,
		RegistrationStatus status,
		Instant joinedAt,
		int remainingSeats) {

	static RegistrationResponse from(RegistrationResult result) {
		var registration = result.registration();
		return new RegistrationResponse(
				registration.id(),
				registration.eventId(),
				registration.studentId(),
				registration.status(),
				registration.joinedAt(),
				result.remainingSeats());
	}
}
