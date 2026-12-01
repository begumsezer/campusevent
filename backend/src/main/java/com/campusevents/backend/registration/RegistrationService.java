package com.campusevents.backend.registration;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;

public class RegistrationService {

	private final Clock clock;
	private final EventLookup events;
	private final RegistrationRepository registrations;
	private final ConcurrentHashMap<Long, Object> registrationLocks = new ConcurrentHashMap<>();

	public RegistrationService(Clock clock, EventLookup events, RegistrationRepository registrations) {
		this.clock = clock;
		this.events = events;
		this.registrations = registrations;
	}

	public RegistrationResult register(Long eventId, Long studentId) {
		// One registration at a time per event. Persistence will lock the event row with SELECT FOR UPDATE.
		synchronized (registrationLocks.computeIfAbsent(eventId, ignored -> new Object())) {
			return registerWhileHoldingEventLock(eventId, studentId);
		}
	}

	private RegistrationResult registerWhileHoldingEventLock(Long eventId, Long studentId) {
		EventSnapshot event = events.findById(eventId);
		rejectIfOutsideRegistrationWindow(event);
		rejectIfAlreadyRegistered(eventId, studentId);
		rejectIfEventIsFull(event);
		int remainingSeats = event.capacity() - registrations.countByEventId(eventId) - 1;
		Registration registration = new Registration(registrations.nextId(), RegistrationStatus.CONFIRMED, clock.instant());
		registrations.save(studentId, eventId, registration);
		return new RegistrationResult(registration, remainingSeats);
	}

	private void rejectIfOutsideRegistrationWindow(EventSnapshot event) {
		Instant now = clock.instant();
		if (event.status() != EventStatus.PUBLISHED
				|| now.isBefore(event.registrationOpensAt())
				|| !now.isBefore(event.registrationClosesAt())) {
			throw new RegistrationClosedException();
		}
	}

	private void rejectIfAlreadyRegistered(Long eventId, Long studentId) {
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
