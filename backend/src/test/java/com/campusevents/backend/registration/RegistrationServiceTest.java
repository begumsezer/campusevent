package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;

class RegistrationServiceTest {

	private static final Long STUDENT_ID = 1L;
	private static final Long OTHER_STUDENT_ID = 3L;
	private static final Long EVENT_ID = 2L;
	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

	@Test
	void registersConfirmedWhenEventIsPublishedOpenAndHasCapacity() {
		RegistrationResult result = serviceFor(publishedOpenEvent(), new InMemoryRegistrationRepository())
				.register(EVENT_ID, STUDENT_ID);

		assertThat(result.registration().id()).isEqualTo(1L);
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
				.isInstanceOf(DuplicateRegistrationException.class)
				.satisfies(thrown -> {
					DuplicateRegistrationException duplicate = (DuplicateRegistrationException) thrown;
					assertThat(duplicate.code()).isEqualTo("DUPLICATE_REGISTRATION");
					assertThat(duplicate.httpStatus()).isEqualTo(409);
				});
		assertThat(registrations.countByStudentIdAndEventId(STUDENT_ID, EVENT_ID)).isEqualTo(1);
	}

	@Test
	void rejectsRegistrationWhenCapacityIsFull() {
		EventSnapshot event = new EventSnapshot(
				EVENT_ID,
				1,
				EventStatus.PUBLISHED,
				Instant.parse("2026-12-01T09:00:00Z"),
				Instant.parse("2026-12-01T18:00:00Z"));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		service.register(EVENT_ID, STUDENT_ID);

		assertThatThrownBy(() -> service.register(EVENT_ID, OTHER_STUDENT_ID))
				.isInstanceOf(EventFullException.class)
				.satisfies(thrown -> {
					EventFullException full = (EventFullException) thrown;
					assertThat(full.code()).isEqualTo("EVENT_FULL");
					assertThat(full.httpStatus()).isEqualTo(409);
				});
		assertThat(registrations.countByStudentIdAndEventId(OTHER_STUDENT_ID, EVENT_ID)).isZero();
		assertThat(registrations.countByStudentIdAndEventId(STUDENT_ID, EVENT_ID)).isEqualTo(1);
	}

	@Test
	void rejectsRegistrationBeforeOpensAt() {
		Instant opensAt = Instant.parse("2026-12-01T09:00:00Z");
		EventSnapshot event = publishedEvent(opensAt, Instant.parse("2026-12-01T18:00:00Z"));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations, Clock.fixed(opensAt.minusSeconds(1), ZoneOffset.UTC));

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.countByStudentIdAndEventId(STUDENT_ID, EVENT_ID)).isZero();
	}

	@Test
	void acceptsRegistrationAtExactOpensAt() {
		Instant opensAt = Instant.parse("2026-12-01T09:00:00Z");
		EventSnapshot event = publishedEvent(opensAt, Instant.parse("2026-12-01T18:00:00Z"));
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
				Instant.parse("2026-12-01T18:00:00Z"));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations);

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.countByStudentIdAndEventId(STUDENT_ID, EVENT_ID)).isZero();
	}

	@Test
	void confirmsExactlyOneRegistrationWhenTwoStudentsRequestTheLastSeat() throws Exception {
		EventSnapshot event = new EventSnapshot(
				EVENT_ID,
				1,
				EventStatus.PUBLISHED,
				Instant.parse("2026-12-01T09:00:00Z"),
				Instant.parse("2026-12-01T18:00:00Z"));
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository(50);
		RegistrationService service = serviceFor(event, registrations);
		CyclicBarrier start = new CyclicBarrier(2);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			Future<Object> first = pool.submit(() -> registerAfter(start, service, STUDENT_ID));
			Future<Object> second = pool.submit(() -> registerAfter(start, service, OTHER_STUDENT_ID));
			List<Object> results = List.of(first.get(2, TimeUnit.SECONDS), second.get(2, TimeUnit.SECONDS));

			assertThat(results).filteredOn(RegistrationStatus.CONFIRMED::equals).hasSize(1);
			assertThat(results).filteredOn(EventFullException.class::isInstance).hasSize(1);
			assertThat(registrations.countByEventId(EVENT_ID)).isEqualTo(1);
		} finally {
			pool.shutdownNow();
		}
	}

	private static Object registerAfter(CyclicBarrier start, RegistrationService service, Long studentId) {
		try {
			start.await(2, TimeUnit.SECONDS);
			return service.register(EVENT_ID, studentId).registration().status();
		} catch (EventFullException full) {
			return full;
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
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
		EventSnapshot event = publishedEvent(opensAt, closesAt);
		InMemoryRegistrationRepository registrations = new InMemoryRegistrationRepository();
		RegistrationService service = serviceFor(event, registrations, Clock.fixed(now, ZoneOffset.UTC));

		assertThatThrownBy(() -> service.register(EVENT_ID, STUDENT_ID))
				.isInstanceOf(RegistrationClosedException.class)
				.satisfies(thrown -> {
					RegistrationClosedException closed = (RegistrationClosedException) thrown;
					assertThat(closed.code()).isEqualTo("REGISTRATION_CLOSED");
					assertThat(closed.httpStatus()).isEqualTo(422);
				});
		assertThat(registrations.countByStudentIdAndEventId(STUDENT_ID, EVENT_ID)).isZero();
	}

	private static EventSnapshot publishedOpenEvent() {
		return publishedEvent(Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-01T18:00:00Z"));
	}

	private static EventSnapshot publishedEvent(Instant opensAt, Instant closesAt) {
		return new EventSnapshot(EVENT_ID, 2, EventStatus.PUBLISHED, opensAt, closesAt);
	}

	private static RegistrationService serviceFor(EventSnapshot event, RegistrationRepository registrations) {
		return serviceFor(event, registrations, CLOCK);
	}

	private static RegistrationService serviceFor(EventSnapshot event, RegistrationRepository registrations, Clock clock) {
		return new RegistrationService(clock, new FixedEventLookup(event), registrations);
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

	private static final class InMemoryRegistrationRepository implements RegistrationRepository {

		private final Map<String, Integer> counts = new ConcurrentHashMap<>();
		private final Map<Long, Integer> countsByEvent = new ConcurrentHashMap<>();
		private final AtomicLong ids = new AtomicLong();
		private final long countDelayMillis;

		private InMemoryRegistrationRepository() {
			this(0);
		}

		private InMemoryRegistrationRepository(long countDelayMillis) {
			this.countDelayMillis = countDelayMillis;
		}

		@Override
		public long nextId() {
			return ids.incrementAndGet();
		}

		@Override
		public void save(Long studentId, Long eventId, Registration registration) {
			counts.merge(key(studentId, eventId), 1, Integer::sum);
			countsByEvent.merge(eventId, 1, Integer::sum);
		}

		@Override
		public int countByStudentIdAndEventId(Long studentId, Long eventId) {
			return counts.getOrDefault(key(studentId, eventId), 0);
		}

		@Override
		public int countByEventId(Long eventId) {
			int count = countsByEvent.getOrDefault(eventId, 0);
			if (countDelayMillis > 0) {
				try {
					Thread.sleep(countDelayMillis);
				} catch (InterruptedException interrupted) {
					Thread.currentThread().interrupt();
				}
			}
			return count;
		}

		private static String key(Long studentId, Long eventId) {
			return studentId + ":" + eventId;
		}
	}
}
