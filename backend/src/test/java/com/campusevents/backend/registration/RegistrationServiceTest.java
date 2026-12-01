package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;

class RegistrationServiceTest {

	@Test
	void registersConfirmedWhenEventIsPublishedOpenAndHasCapacity() {
		UUID studentId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID eventId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
		EventSnapshot event = new EventSnapshot(
				eventId,
				2,
				EventStatus.PUBLISHED,
				Instant.parse("2026-12-01T09:00:00Z"),
				Instant.parse("2026-12-01T18:00:00Z"));
		RegistrationService service = new RegistrationService(clock, new FixedEventLookup(event));

		Registration registration = service.register(studentId, eventId);

		assertThat(registration.status()).isEqualTo(RegistrationStatus.CONFIRMED);
	}

	@Test
	void returnsConfirmedStatusAndRemainingSeats() {
		UUID studentId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID eventId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
		EventSnapshot event = new EventSnapshot(
				eventId,
				2,
				EventStatus.PUBLISHED,
				Instant.parse("2026-12-01T09:00:00Z"),
				Instant.parse("2026-12-01T18:00:00Z"));
		RegistrationService service = new RegistrationService(clock, new FixedEventLookup(event));

		Registration registration = service.register(studentId, eventId);

		assertThat(registration.status()).isEqualTo(RegistrationStatus.CONFIRMED);
		assertThat((Object) registration.remainingSeats()).isEqualTo(event.capacity() - 1);
	}

	private static final class FixedEventLookup implements EventLookup {

		private final EventSnapshot event;

		private FixedEventLookup(EventSnapshot event) {
			this.event = event;
		}

		@Override
		public EventSnapshot findById(UUID eventId) {
			return event.id().equals(eventId) ? event : null;
		}
	}
}
