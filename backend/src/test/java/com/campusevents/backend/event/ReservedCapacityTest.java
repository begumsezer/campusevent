package com.campusevents.backend.event;

import com.campusevents.backend.auth.InMemoryUserRepository;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.registration.RegistrationResult;
import com.campusevents.backend.registration.RegistrationService;
import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservedCapacityTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Instant OPENS = Instant.parse("2026-06-01T08:00:00Z");
    private static final Instant RELEASE_AT = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-06-01T18:00:00Z");
    private static final Instant CANCEL_DEADLINE = Instant.parse("2026-06-01T17:00:00Z");
    private static final Instant STARTS = Instant.parse("2026-06-01T20:00:00Z");
    private static final Instant ENDS = Instant.parse("2026-06-01T22:00:00Z");

    private InMemoryEventRepository eventRepository;
    private EventService eventService;
    private InMemoryUserRepository userRepository;
    private InMemoryRegistrationRepository registrationRepository;

    @BeforeEach
    void setUp() {
        eventRepository = new InMemoryEventRepository();
        eventService = new EventService(eventRepository);
        userRepository = new InMemoryUserRepository();
        registrationRepository = new InMemoryRegistrationRepository();
    }

    @Test
    void organizerCanConfigureReservedCapacityBySeatCountAndPercentage() {
        Event event = createPublishedEvent(10L, 10);

        Event configured = eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 4, null, RELEASE_AT));
        assertThat(configured.getReservedGroup()).isEqualTo("CS_CLUB");
        assertThat(configured.getReservedCapacity()).isEqualTo(4);
        assertThat(configured.getReservationReleaseAt()).isEqualTo(RELEASE_AT);

        Event byPercent = eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", null, 30, RELEASE_AT));
        assertThat(byPercent.getReservedCapacity()).isEqualTo(3);

        ReservedCapacityResponse response = eventService.getReservedCapacity(event.getId(), 10L);
        assertThat(response.totalCapacity()).isEqualTo(10);
        assertThat(response.reservedCapacity()).isEqualTo(3);
        assertThat(response.generalCapacity()).isEqualTo(7);
    }

    @Test
    void invalidReservedCapacityIsRejectedWithoutModifyingExistingData() {
        Event event = createPublishedEvent(10L, 5);
        eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 2, null, RELEASE_AT));

        assertThatThrownBy(() -> eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", -1, null, RELEASE_AT)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 6, null, RELEASE_AT)))
                .isInstanceOf(IllegalArgumentException.class);

        Event unchanged = eventRepository.findById(event.getId()).orElseThrow();
        assertThat(unchanged.getReservedGroup()).isEqualTo("CS_CLUB");
        assertThat(unchanged.getReservedCapacity()).isEqualTo(2);
    }

    @Test
    void anotherOrganizerCannotConfigureReservedCapacity() {
        Event event = createPublishedEvent(10L, 5);

        assertThatThrownBy(() -> eventService.configureReservedCapacity(
                event.getId(), 99L, new ReservedCapacityRequest("CS_CLUB", 2, null, RELEASE_AT)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void nonEligibleStudentCannotOccupyReservedSeatsBeforeReleaseTime() {
        Event event = createPublishedEvent(10L, 3);
        eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 2, null, RELEASE_AT));

        User nonEligible1 = saveStudent("a@uni.edu", "MATH");
        User nonEligible2 = saveStudent("b@uni.edu", "MATH");
        User eligible = saveStudent("c@uni.edu", "CS_CLUB");

        RegistrationService service = registrationServiceAt(NOW);

        // 1 general seat available -> first non-eligible student gets CONFIRMED
        RegistrationResult r1 = service.register(event.getId(), nonEligible1.getId());
        assertThat(r1.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);

        // General capacity exhausted; 2 seats are reserved -> second non-eligible student is WAITLISTED
        RegistrationResult r2 = service.register(event.getId(), nonEligible2.getId());
        assertThat(r2.registration().status()).isEqualTo(RegistrationStatus.WAITLISTED);

        // Eligible group member can occupy a reserved seat
        RegistrationResult r3 = service.register(event.getId(), eligible.getId());
        assertThat(r3.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void unusedReservedSeatsBecomeAvailableAfterReleaseTimeAndPromoteWaitlist() {
        Event event = createPublishedEvent(10L, 3);
        eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 2, null, RELEASE_AT));

        User nonEligible1 = saveStudent("a@uni.edu", "MATH");
        User nonEligible2 = saveStudent("b@uni.edu", "MATH");
        User nonEligible3 = saveStudent("c@uni.edu", "MATH");

        RegistrationService beforeRelease = registrationServiceAt(NOW);
        beforeRelease.register(event.getId(), nonEligible1.getId()); // CONFIRMED (general)
        beforeRelease.register(event.getId(), nonEligible2.getId()); // WAITLISTED

        // At release time, unused reserved seats open for waitlist promotion and general registration
        RegistrationService atRelease = registrationServiceAt(RELEASE_AT);
        List<Registration> promoted = atRelease.releaseUnusedReservedSeats(event.getId());
        assertThat(promoted).hasSize(1);
        assertThat(promoted.getFirst().studentId()).isEqualTo(nonEligible2.getId());
        assertThat(promoted.getFirst().status()).isEqualTo(RegistrationStatus.CONFIRMED);

        RegistrationResult r3 = atRelease.register(event.getId(), nonEligible3.getId());
        assertThat(r3.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void reservedSeatStaysRestrictedUntilTheReleaseInstantThenOpens() {
        assertThat(secondNonEligibleStatus(RELEASE_AT.minusSeconds(1))).isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(secondNonEligibleStatus(RELEASE_AT)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(secondNonEligibleStatus(RELEASE_AT.plusSeconds(1))).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void twoNonEligibleStudentsCannotBothTakeTheLastGeneralSeat() throws Exception {
        Event event = createPublishedEvent(10L, 2);
        eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 1, null, RELEASE_AT));
        User first = saveStudent("race-a@uni.edu", "MATH");
        User second = saveStudent("race-b@uni.edu", "MATH");
        RegistrationService service = registrationServiceAt(NOW);
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<RegistrationStatus> one = pool.submit(() -> registerAfter(start, service, event.getId(), first.getId()));
            Future<RegistrationStatus> two = pool.submit(() -> registerAfter(start, service, event.getId(), second.getId()));
            List<RegistrationStatus> results = List.of(one.get(2, TimeUnit.SECONDS), two.get(2, TimeUnit.SECONDS));

            assertThat(results).containsExactlyInAnyOrder(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITLISTED);
            assertThat(confirmedCount(event.getId())).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    private RegistrationStatus secondNonEligibleStatus(Instant now) {
        Event event = createPublishedEvent(10L, 2);
        eventService.configureReservedCapacity(
                event.getId(), 10L, new ReservedCapacityRequest("CS_CLUB", 1, null, RELEASE_AT));
        User seated = saveStudent("seated-" + now.toEpochMilli() + "@uni.edu", "MATH");
        User arriving = saveStudent("arriving-" + now.toEpochMilli() + "@uni.edu", "MATH");
        RegistrationResult first = registrationServiceAt(RELEASE_AT.minusSeconds(60))
                .register(event.getId(), seated.getId());
        RegistrationResult second = registrationServiceAt(now).register(event.getId(), arriving.getId());

        assertThat(first.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(registrationRepository.findById(first.registration().id()).orElseThrow().status())
                .isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(confirmedCount(event.getId())).isLessThanOrEqualTo(2);
        return second.registration().status();
    }

    private static RegistrationStatus registerAfter(
            CyclicBarrier start, RegistrationService service, Long eventId, Long studentId) throws Exception {
        start.await(2, TimeUnit.SECONDS);
        return service.register(eventId, studentId).registration().status();
    }

    private long confirmedCount(Long eventId) {
        return registrationRepository.findByEventId(eventId).stream()
                .filter(registration -> registration.status() == RegistrationStatus.CONFIRMED)
                .count();
    }

    private Event createPublishedEvent(Long organizerId, int capacity) {
        Event event = eventService.createEvent(
                organizerId, "Tech Talk", "Desc", capacity, OPENS, CLOSES, STARTS, ENDS, CANCEL_DEADLINE);
        return eventService.publishEvent(event.getId(), organizerId, NOW);
    }

    private User saveStudent(String email, String group) {
        return userRepository.save(new User(null, email, "hash", "Student", Role.STUDENT, true, group));
    }

    private RegistrationService registrationServiceAt(Instant instant) {
        Clock fixedClock = Clock.fixed(instant, ZoneOffset.UTC);
        WaitlistService waitlistService = new WaitlistService(registrationRepository, fixedClock);
        RegistrationService service = new RegistrationService(
                fixedClock, eventService, registrationRepository, waitlistService, eventRepository);
        // wire userRepository via reflection-free package helper or setter? Use reflection since different package:
        try {
            var method = RegistrationService.class.getDeclaredMethod("enableUserLookup", com.campusevents.backend.auth.UserRepository.class);
            method.setAccessible(true);
            method.invoke(service, userRepository);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return service;
    }
}