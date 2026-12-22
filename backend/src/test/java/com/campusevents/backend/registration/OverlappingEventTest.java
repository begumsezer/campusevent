package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import com.campusevents.registration.InMemoryRegistrationRepository;
import org.junit.jupiter.api.Test;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventRepository;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistService;

class OverlappingEventTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
    private static final Instant OPENS = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-12-01T18:00:00Z");
    private static final Instant CANCEL_DEADLINE = Instant.parse("2026-12-02T08:00:00Z");

    @Test
    void rejectsRegistrationWhenStudentHasOverlappingActiveEvent() {
        Event eventA = publishedEvent(1L, 10,
                Instant.parse("2026-12-02T10:00:00Z"), Instant.parse("2026-12-02T12:00:00Z"));
        Event eventB = publishedEvent(2L, 10,
                Instant.parse("2026-12-02T11:00:00Z"), Instant.parse("2026-12-02T13:00:00Z"));

        var registrations = new InMemoryRegistrationRepository();
        var service = serviceFor(List.of(eventA, eventB), registrations);

        service.register(1L, 100L);

        assertThatThrownBy(() -> service.register(2L, 100L))
                .isInstanceOf(OverlappingEventRegistrationException.class)
                .satisfies(ex -> {
                    OverlappingEventRegistrationException overlap = (OverlappingEventRegistrationException) ex;
                    assertThat(overlap.code()).isEqualTo("OVERLAPPING_EVENT_REGISTRATION");
                    assertThat(overlap.httpStatus()).isEqualTo(409);
                });
        assertThat(registrations.findByEventId(2L)).isEmpty();
    }

    @Test
    void allowsRegistrationForAdjacentEventsTouchingAtBoundary() {
        Event eventA = publishedEvent(1L, 10,
                Instant.parse("2026-12-02T10:00:00Z"), Instant.parse("2026-12-02T12:00:00Z"));
        Event eventB = publishedEvent(2L, 10,
                Instant.parse("2026-12-02T12:00:00Z"), Instant.parse("2026-12-02T14:00:00Z"));

        var registrations = new InMemoryRegistrationRepository();
        var service = serviceFor(List.of(eventA, eventB), registrations);

        service.register(1L, 100L);
        RegistrationResult result = service.register(2L, 100L);

        assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void allowsRegistrationWhenOverlappingEventWasCancelled() {
        Event eventA = publishedEvent(1L, 10,
                Instant.parse("2026-12-02T10:00:00Z"), Instant.parse("2026-12-02T12:00:00Z"));
        Event eventB = publishedEvent(2L, 10,
                Instant.parse("2026-12-02T11:00:00Z"), Instant.parse("2026-12-02T13:00:00Z"));

        var registrations = new InMemoryRegistrationRepository();
        registrations.save(Registration.newRegistration(1L, 100L, RegistrationStatus.CANCELLED, CLOCK.instant()));
        var service = serviceFor(List.of(eventA, eventB), registrations);

        RegistrationResult result = service.register(2L, 100L);

        assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void waitlistPromotionSkipsConflictingStudentAndPromotesNextEligible() {
        Event eventA = publishedEvent(1L, 2,
                Instant.parse("2026-12-02T10:00:00Z"), Instant.parse("2026-12-02T12:00:00Z"));
        Event eventB = publishedEvent(2L, 2,
                Instant.parse("2026-12-02T11:00:00Z"), Instant.parse("2026-12-02T13:00:00Z"));

        var registrations = new InMemoryRegistrationRepository();
        var service = serviceFor(List.of(eventA, eventB), registrations);

        Instant now = CLOCK.instant();
        // Student 10 has a confirmed seat in event A
        var confirmedA = registrations.save(Registration.newRegistration(1L, 10L, RegistrationStatus.CONFIRMED, now));
        registrations.save(Registration.newRegistration(1L, 11L, RegistrationStatus.CONFIRMED, now));
        // Student 20 is first in waitlist for event A, BUT is also confirmed in overlapping event B
        var conflictingWaitlist = registrations.save(
                Registration.newRegistration(1L, 20L, RegistrationStatus.WAITLISTED, now.plusSeconds(1)));
        registrations.save(Registration.newRegistration(2L, 20L, RegistrationStatus.CONFIRMED, now));
        // Student 21 is second in waitlist for event A and has NO conflict
        var eligibleWaitlist = registrations.save(
                Registration.newRegistration(1L, 21L, RegistrationStatus.WAITLISTED, now.plusSeconds(2)));

        service.cancel(confirmedA.id(), 10L, RegistrationStatus.CONFIRMED);

        assertThat(registrations.findById(confirmedA.id()).orElseThrow().status())
                .isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(registrations.findById(conflictingWaitlist.id()).orElseThrow().status())
                .isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(registrations.findById(eligibleWaitlist.id()).orElseThrow().status())
                .isEqualTo(RegistrationStatus.CONFIRMED);
    }

    private static Event publishedEvent(Long id, int capacity, Instant startsAt, Instant endsAt) {
        Event event = new Event(id, 99L, "Event " + id, "Desc", capacity,
                OPENS, CLOSES, startsAt, endsAt, CANCEL_DEADLINE);
        event.publish(CLOCK.instant());
        return event;
    }

    private static RegistrationService serviceFor(List<Event> eventList, InMemoryRegistrationRepository registrations) {
        EventRepository repo = new EventRepository() {
            @Override
            public Event save(Event event) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<Event> findById(Long id) {
                return eventList.stream().filter(e -> e.getId().equals(id)).findFirst();
            }

            @Override
            public List<Event> findAll() {
                return eventList;
            }

            @Override
            public List<Event> findByOrganizerId(Long organizerId) {
                return eventList.stream().filter(e -> e.getOrganizerId().equals(organizerId)).toList();
            }
        };

        EventLookup lookup = eventId -> repo.findById(eventId)
                .map(e -> new EventSnapshot(
                        e.getId(), e.getCapacity(), e.getStatus(),
                        e.getRegistrationOpensAt(), e.getRegistrationClosesAt(),
                        e.getCancellationDeadline(), e.getStartsAt(), e.getEndsAt(),
                        e.getReservedGroup(), e.getReservedCapacity(), e.getReservationReleaseAt()))
                .orElse(null);

        return new RegistrationService(CLOCK, lookup, registrations, new WaitlistService(registrations, CLOCK), repo);
    }
}