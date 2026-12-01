package com.campusevents.backend.registration;

import java.time.Clock;
import java.util.UUID;

import com.campusevents.backend.event.EventLookup;

public class RegistrationService {

	private final Clock clock;
	private final EventLookup events;

	public RegistrationService(Clock clock, EventLookup events) {
		this.clock = clock;
		this.events = events;
	}

	public Registration register(UUID studentId, UUID eventId) {
		return new Registration(RegistrationStatus.CONFIRMED, events.findById(eventId).capacity() - 1);
	}
}
