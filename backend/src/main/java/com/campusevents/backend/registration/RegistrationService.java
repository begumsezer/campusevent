package com.campusevents.backend.registration;

import java.time.Clock;
import java.util.UUID;

import com.campusevents.backend.event.EventLookup;

public class RegistrationService {

	private final Clock clock;
	private final EventLookup events;
	private final RegistrationRepository registrations;

	public RegistrationService(Clock clock, EventLookup events, RegistrationRepository registrations) {
		this.clock = clock;
		this.events = events;
		this.registrations = registrations;
	}

	public Registration register(UUID studentId, UUID eventId) {
		rejectIfAlreadyRegistered(studentId, eventId);
		int remainingSeats = events.findById(eventId).capacity() - 1;
		Registration registration = new Registration(RegistrationStatus.CONFIRMED, remainingSeats);
		registrations.save(studentId, eventId, registration);
		return registration;
	}

	private void rejectIfAlreadyRegistered(UUID studentId, UUID eventId) {
		if (registrations.countByStudentIdAndEventId(studentId, eventId) > 0) {
			throw new DuplicateRegistrationException();
		}
	}
}
