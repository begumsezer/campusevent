package com.campusevents.backend.registration;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;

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
		EventSnapshot event = events.findById(eventId);
		rejectIfOutsideRegistrationWindow(event);
		rejectIfAlreadyRegistered(studentId, eventId);
		rejectIfEventIsFull(event);
		int remainingSeats = event.capacity() - registrations.countByEventId(eventId) - 1;
		Registration registration = new Registration(RegistrationStatus.CONFIRMED, remainingSeats);
		registrations.save(studentId, eventId, registration);
		return registration;
	}

	private void rejectIfOutsideRegistrationWindow(EventSnapshot event) {
		Instant now = clock.instant();
		if (event.status() != EventStatus.PUBLISHED
				|| now.isBefore(event.registrationOpensAt())
				|| !now.isBefore(event.registrationClosesAt())) {
			throw new RegistrationClosedException();
		}
	}

	private void rejectIfAlreadyRegistered(UUID studentId, UUID eventId) {
		if (registrations.countByStudentIdAndEventId(studentId, eventId) > 0) {
			throw new DuplicateRegistrationException();
		}
	}

	// B10 replaces this rejection with a waiting-list registration.
	private void rejectIfEventIsFull(EventSnapshot event) {
		if (registrations.countByEventId(event.id()) >= event.capacity()) {
			throw new EventFullException();
		}
	}
}
