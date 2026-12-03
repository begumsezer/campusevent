package com.campusevents.backend.registration;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistPolicy;
import com.campusevents.waitlist.WaitlistService;

@Service
public class RegistrationService {

	private final Clock clock;
	private final EventLookup events;
	private final RegistrationRepository registrations;
	private final WaitlistService waitlist;
	private final ConcurrentHashMap<Long, Object> registrationLocks = new ConcurrentHashMap<>();

	public RegistrationService(Clock clock, EventLookup events, RegistrationRepository registrations,
			WaitlistService waitlist) {
		this.clock = clock;
		this.events = events;
		this.registrations = registrations;
		this.waitlist = waitlist;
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
		long confirmed = WaitlistPolicy.countByStatus(registrations.findByEventId(eventId), RegistrationStatus.CONFIRMED);
		if (confirmed >= event.capacity()) {
			// B10 owns the waiting list. A full event joins it instead of creating another CONFIRMED registration.
			Registration waitlisted = waitlist.joinWaitlist(eventId, event.capacity(), studentId);
			return new RegistrationResult(waitlisted, 0);
		}
		Registration registration = registrations.save(Registration.newRegistration(
				eventId, studentId, RegistrationStatus.CONFIRMED, clock.instant()));
		int remainingSeats = event.capacity() - (int) confirmed - 1;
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
		boolean alreadyActive = registrations.findByEventId(eventId).stream()
				.anyMatch(registration -> registration.studentId() == studentId && registration.isActive());
		if (alreadyActive) {
			throw new DuplicateRegistrationException(eventId, studentId);
		}
	}
}
