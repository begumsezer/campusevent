package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventRepository;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistFullException;
import com.campusevents.waitlist.WaitlistPolicy;
import com.campusevents.waitlist.WaitlistService;

class RegistrationServiceTest {

	private static final Long STUDENT_ID = 1L;
	private static final Long OTHER_STUDENT_ID = 3L;
	private static final Long EVENT_ID = 2L;
	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

	@Test
	void cancellingConfirmedPromotesEarliestWaitlistedOnlyOnce() {
		var registrations = new InMemoryRegistrationRepository();
		var service = serviceFor(publishedOpenEvent(), registrations);
		Instant now = CLOCK.instant();
		var confirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now));
		var earliest = registrations.save(Registration.newRegistration(EVENT_ID, OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED, now));
		var later = registrations.save(Registration.newRegistration(EVENT_ID, 4L, RegistrationStatus.WAITLISTED, now));

		service.cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);
		service.cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);

		assertThat(registrations.findById(confirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(registrations.findById(earliest.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat(registrations.findById(later.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.WAITLISTED);
		assertThat(new WaitlistService(registrations, CLOCK).getMyRegistration(EVENT_ID, 4L).waitlistPosition()).isEqualTo(1);
	}

	@Test
	void doesNotPromoteWhenConfirmedCountWouldExceedEventCapacity() {
		var registrations = new InMemoryRegistrationRepository();
		Instant now = CLOCK.instant();
		var event = new EventSnapshot(EVENT_ID, 1, EventStatus.PUBLISHED,
				now.minusSeconds(3600), now.plusSeconds(3600), now.plusSeconds(3600), now.plusSeconds(14400));
		var firstConfirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now));
		registrations.save(Registration.newRegistration(EVENT_ID, 4L, RegistrationStatus.CONFIRMED, now));
		var waiting = registrations.save(Registration.newRegistration(EVENT_ID, OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED, now));

		serviceFor(event, registrations).cancel(firstConfirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);

		assertThat(registrations.findById(firstConfirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(registrations.findById(waiting.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.WAITLISTED);
		assertThat(confirmedCount(registrations)).isEqualTo(1);
	}

	@Test
	void allowsStudentToLeaveWaitlistAfterCancellationDeadlineButBeforeEventStarts() {
		var registrations = new InMemoryRegistrationRepository();
		Instant now = CLOCK.instant();
		var event = new EventSnapshot(EVENT_ID, 1, EventStatus.PUBLISHED,
				now.minusSeconds(7200), now.minusSeconds(3600), now.minusSeconds(60), now.plusSeconds(3600));
		registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now.minusSeconds(3600)));
		var waiting = registrations.save(Registration.newRegistration(EVENT_ID, OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED, now.minusSeconds(1800)));

		serviceFor(event, registrations).cancel(waiting.id(), OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED);

		assertThat(registrations.findById(waiting.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(confirmedCount(registrations)).isEqualTo(1);
	}

	@Test
	void promotesEarliestWaitlistedOneSecondBeforePromotionCutoff() {
		var registrations = new InMemoryRegistrationRepository();
		Instant now = CLOCK.instant();
		var event = new EventSnapshot(EVENT_ID, 1, EventStatus.PUBLISHED,
				now.minusSeconds(3600), now.plusSeconds(3600), now.plusSeconds(3600), now.plusSeconds(7201));
		var confirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now));
		var waiting = registrations.save(Registration.newRegistration(EVENT_ID, OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED, now));

		serviceFor(event, registrations).cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);

		assertThat(registrations.findById(confirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(registrations.findById(waiting.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CONFIRMED);
	}

	@Test
	void leavesSeatAvailableWhenWaitlistIsEmpty() {
		var registrations = new InMemoryRegistrationRepository();
		var service = serviceFor(publishedOpenEvent(), registrations);
		var confirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, CLOCK.instant()));

		service.cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);

		assertThat(registrations.findById(confirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(confirmedCount(registrations)).isZero();
	}


	@Test
	void cancellationAtPromotionCutoffLeavesWaitlistedStudentsInQueue() {
		var registrations = new InMemoryRegistrationRepository();
		Instant now = CLOCK.instant();
		var event = new EventSnapshot(EVENT_ID, 1, EventStatus.REGISTRATION_CLOSED,
				now.minusSeconds(3600), now.minusSeconds(600), now.plusSeconds(3600), now.plusSeconds(7200));
		var confirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now));
		var waiting = registrations.save(Registration.newRegistration(EVENT_ID, OTHER_STUDENT_ID, RegistrationStatus.WAITLISTED, now));

		serviceFor(event, registrations).cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED);

		assertThat(registrations.findById(confirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CANCELLED);
		assertThat(registrations.findById(waiting.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.WAITLISTED);
	}

	@Test
	void rejectsCancellationAtTheDeadlineWithoutMutatingRegistration() {
		var registrations = new InMemoryRegistrationRepository();
		Instant now = CLOCK.instant();
		var event = new EventSnapshot(EVENT_ID, 1, EventStatus.PUBLISHED,
				now.minusSeconds(3600), now.plusSeconds(600), now, now.plusSeconds(10800));
		var confirmed = registrations.save(Registration.newRegistration(EVENT_ID, STUDENT_ID, RegistrationStatus.CONFIRMED, now));
		assertThatThrownBy(() -> serviceFor(event, registrations).cancel(confirmed.id(), STUDENT_ID, RegistrationStatus.CONFIRMED))
				.isInstanceOfSatisfying(org.springframework.web.server.ResponseStatusException.class,
						error -> assertThat(error.getStatusCode().value()).isEqualTo(422));
		assertThat(registrations.findById(confirmed.id()).orElseThrow().status()).isEqualTo(RegistrationStatus.CONFIRMED);
	}

	@Test
	void registersConfirmedWhenEventIsPublishedOpenAndHasCapacity() {
		RegistrationResult result = serviceFor(publishedOpenEvent(), new InMemoryRegistrationRepository())
				.register(EVENT_ID, STUDENT_ID);

		assertThat(result.registration().id()).isEqualTo(1L);
		assertThat(result.registration().eventId()).isEqualTo(EVENT_ID);
		assertThat(result.registration().studentId()).isEqualTo(STUDENT_ID);
		assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat(result.registration().joinedAt()).isEqualTo(CLOCK.instant());
	}

	@Test
	void returnsConfirmedStatusAndRemainingSeats() {
		EventSnapshot event = publishedOpenEvent();
		RegistrationResult result = serviceFor(event, new InMemoryRegistrationRepository()).register(EVENT_ID, STUDENT_ID);

		assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat(result.remainingSeats()).isEqualTo(event.capacity() - 1);
	}

	@Test
	void rejectsDuplicateRegistration() {
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(publishedOpenEvent(), registrations);

		service.register(EVENT_ID, STUDENT_ID);

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(DuplicateRegistrationException.class);
		assertThat(DuplicateRegistrationException.CODE).isEqualTo("DUPLICATE_REGISTRATION");
		assertThat(registrations.findByEventId(EVENT_ID)).hasSize(1);
	}

	@Test
	void allowsANewRegistrationAfterThePreviousOneWasCancelled() {
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		registrations.save(Registration.newRegistration(
				EVENT_ID, STUDENT_ID, RegistrationStatus.CANCELLED, CLOCK.instant().minusSeconds(60)));
		RegistrationService service = serviceFor(publishedOpenEvent(), registrations);

		RegistrationResult result = service.register(EVENT_ID, STUDENT_ID);

		assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat(confirmedCount(registrations)).isEqualTo(1);
	}

	@Test
	void joinsWaitlistWhenNoConfirmedSeatRemains() {
		EventSnapshot event = publishedEvent(2);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		service.register(EVENT_ID, STUDENT_ID);
		service.register(EVENT_ID, 4L);

		RegistrationResult result = service.register(EVENT_ID, OTHER_STUDENT_ID);

		assertThat(result.registration().status()).isEqualTo(RegistrationStatus.WAITLISTED);
		assertThat(result.registration().joinedAt()).isEqualTo(CLOCK.instant());
		assertThat(result.remainingSeats()).isZero();
		assertThat(confirmedCount(registrations)).isEqualTo(2);
	}

	@Test
	void attendedRegistrationStillOccupiesItsSeat() {
		EventSnapshot event = publishedEvent(1);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		registrations.save(Registration.newRegistration(
				EVENT_ID, STUDENT_ID, RegistrationStatus.ATTENDED, CLOCK.instant().minusSeconds(60)));
		RegistrationService service = serviceFor(event, registrations);

		assertThatThrownBy(() -> service.register(EVENT_ID, OTHER_STUDENT_ID))
				.isInstanceOf(WaitlistFullException.class);
		assertThat(registrations.findByEventId(EVENT_ID)).hasSize(1);
	}

	@Test
	void rejectsAnotherRegistrationAfterAttendanceWasRecorded() {
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		registrations.save(Registration.newRegistration(
				EVENT_ID, STUDENT_ID, RegistrationStatus.NO_SHOW, CLOCK.instant().minusSeconds(60)));
		RegistrationService service = serviceFor(publishedOpenEvent(), registrations);

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(DuplicateRegistrationException.class);
		assertThat(registrations.findByEventId(EVENT_ID)).hasSize(1);
	}

	@Test
	void rejectsRegistrationWhenTheEventIsCancelled() {
		Instant closesAt = Instant.parse("2026-12-01T18:00:00Z");
		EventSnapshot event = new EventSnapshot(
				EVENT_ID, 2, EventStatus.CANCELLED,
				Instant.parse("2026-12-01T09:00:00Z"), closesAt, closesAt, closesAt.plusSeconds(7200));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class);
		assertThat(registrations.findByEventId(EVENT_ID)).isEmpty();
	}

	@Test
	void rejectsRegistrationWhenTheWaitlistIsFull() {
		EventSnapshot event = publishedEvent(1);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		service.register(EVENT_ID, STUDENT_ID);

		assertThatThrownBy(() -> service.register(EVENT_ID, OTHER_STUDENT_ID))
				.isInstanceOf(WaitlistFullException.class);
		assertThat(WaitlistFullException.CODE).isEqualTo("WAITLIST_FULL");
		assertThat(registrations.findByEventId(EVENT_ID)).hasSize(1);
		assertThat(confirmedCount(registrations)).isEqualTo(1);
	}

	@Test
	void rejectsRegistrationBeforeOpensAt() {
		Instant opensAt = Instant.parse("2026-12-01T09:00:00Z");
		EventSnapshot event = publishedEvent(opensAt, Instant.parse("2026-12-01T18:00:00Z"), 2);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations, Clock.fixed(opensAt.minusSeconds(1), ZoneOffset.UTC));

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.findByEventId(EVENT_ID)).isEmpty();
	}

	@Test
	void acceptsRegistrationAtExactOpensAt() {
		Instant opensAt = Instant.parse("2026-12-01T09:00:00Z");
		EventSnapshot event = publishedEvent(opensAt, Instant.parse("2026-12-01T18:00:00Z"), 2);
		Clock clock = Clock.fixed(opensAt, ZoneOffset.UTC);
		RegistrationResult result = serviceFor(event, new InMemoryRegistrationRepository(), clock)
				.register(EVENT_ID, STUDENT_ID);

		assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat(result.registration().joinedAt()).isEqualTo(opensAt);
	}

	@Test
	void rejectsRegistrationWhenEventIsNotPublished() {
		EventSnapshot event = new EventSnapshot(
				EVENT_ID,
				2,
				EventStatus.DRAFT,
				Instant.parse("2026-12-01T09:00:00Z"),
				Instant.parse("2026-12-01T18:00:00Z"), Instant.parse("2026-12-01T18:00:00Z"),
				Instant.parse("2026-12-02T10:00:00Z"));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.findByEventId(EVENT_ID)).isEmpty();
	}

	@Test
	void confirmsExactlyOneRegistrationWhenTwoStudentsRequestTheLastSeat() throws Exception {
		EventSnapshot event = publishedEvent(10);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		for (int seat = 1; seat <= 9; seat++) {
			registrations.save(Registration.newRegistration(
					EVENT_ID, 1000L + seat, RegistrationStatus.CONFIRMED, CLOCK.instant().minusSeconds(3600)));
		}
		RegistrationService service = serviceFor(event, registrations);
		CyclicBarrier start = new CyclicBarrier(2);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			Future<RegistrationStatus> first = pool.submit(() -> registerAfter(start, service, STUDENT_ID));
			Future<RegistrationStatus> second = pool.submit(() -> registerAfter(start, service, OTHER_STUDENT_ID));
			List<RegistrationStatus> results = List.of(first.get(2, TimeUnit.SECONDS), second.get(2, TimeUnit.SECONDS));

			assertThat(results).containsExactlyInAnyOrder(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITLISTED);
			assertThat(confirmedCount(registrations)).isEqualTo(10);
		} finally {
			pool.shutdownNow();
		}
	}

	private static RegistrationStatus registerAfter(CyclicBarrier start, RegistrationService service, Long studentId)
			throws Exception {
		start.await(2, TimeUnit.SECONDS);
		return service.register(EVENT_ID, studentId).registration().status();
	}

	@Test
	void rejectsRegistrationAtExactClosesAt() {
		assertRegistrationClosedAt(Instant.parse("2026-12-01T18:00:00Z"));
	}

	@Test
	void rejectsRegistrationAfterClosesAt() {
		assertRegistrationClosedAt(Instant.parse("2026-12-01T18:00:01Z"));
	}

	private void assertRegistrationClosedAt(Instant now) {
		Instant opensAt = Instant.parse("2026-12-01T09:00:00Z");
		Instant closesAt = Instant.parse("2026-12-01T18:00:00Z");
		EventSnapshot event = publishedEvent(opensAt, closesAt, 2);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations, Clock.fixed(now, ZoneOffset.UTC));

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.findByEventId(EVENT_ID)).isEmpty();
	}

	private static long confirmedCount(RegistrationRepository registrations) {
		return WaitlistPolicy.countByStatus(registrations.findByEventId(EVENT_ID), RegistrationStatus.CONFIRMED);
	}

	private static EventSnapshot publishedOpenEvent() {
		return publishedEvent(Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-01T18:00:00Z"), 2);
	}

	private static EventSnapshot publishedEvent(int capacity) {
		return publishedEvent(Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-01T18:00:00Z"), capacity);
	}

	private static EventSnapshot publishedEvent(Instant opensAt, Instant closesAt, int capacity) {
		return new EventSnapshot(EVENT_ID, capacity, EventStatus.PUBLISHED, opensAt, closesAt, closesAt, closesAt.plusSeconds(7200));
	}

	private static RegistrationService serviceFor(EventSnapshot event, RegistrationRepository registrations) {
		return serviceFor(event, registrations, CLOCK);
	}

	private static RegistrationService serviceFor(EventSnapshot event, RegistrationRepository registrations, Clock clock) {
		return new RegistrationService(clock, new FixedEventLookup(event), registrations,
				new WaitlistService(registrations, clock), unlockedEvents());
	}

	private static EventRepository unlockedEvents() {
		return new EventRepository() {
			@Override
			public Event save(Event event) {
				throw new UnsupportedOperationException();
			}

			@Override
			public Optional<Event> findById(Long id) {
				return Optional.empty();
			}

			@Override
			public List<Event> findAll() {
				return List.of();
			}

			@Override
			public List<Event> findByOrganizerId(Long organizerId) {
				return List.of();
			}
		};
	}

	private static final class FixedEventLookup implements EventLookup {

		private final EventSnapshot event;

		private FixedEventLookup(EventSnapshot event) {
			this.event = event;
		}

		@Override
		public EventSnapshot findById(Long eventId) {
			return event.id().equals(eventId) ? event : null;
		}
	}
}
