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
		if (registrations.countByStudentIdAndEventId(studentId, eventId) > 0) {
			throw new DuplicateRegistrationException();
		}
		Registration registration = new Registration(RegistrationStatus.CONFIRMED, events.findById(eventId).capacity() - 1);
		registrations.save(studentId, eventId, registration);
		return registration;
	}
}
