package com.campusevents.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationNotFoundException;
import com.campusevents.registration.RegistrationStatus;

/** Unit tests for SCRUM-33 (BR-1, BR-4, SR-1, SR-4). */
class WaitlistServiceTest {

    private static final long EVENT = 1L;
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private InMemoryRegistrationRepository repository;
    private WaitlistService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRegistrationRepository();
        service = new WaitlistService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    /** Fills the event: one CONFIRMED registration per seat, students 1001, 1002, ... */
    private void fillEvent(int capacity) {
        for (int i = 1; i <= capacity; i++) {
            repository.save(Registration.newRegistration(EVENT, 1000 + i, RegistrationStatus.CONFIRMED,
                    NOW.minusSeconds(3600)));
        }
    }

    @Test
    @DisplayName("AC1: full event with waiting-list space -> WAITLISTED registration is created")
    void fullEventWithSpaceCreatesWaitlistedRegistration() {
        fillEvent(10);

        Registration registration = service.joinWaitlist(EVENT, 10, 42L);

        assertThat(registration).isNotNull();
        assertThat(registration.id()).isNotNull();
        assertThat(registration.status()).isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(registration.joinedAt()).isEqualTo(NOW);
        assertThat(repository.findById(registration.id())).contains(registration);
    }

    @Test
    @DisplayName("AC2: two students already waitlisted -> the next one gets position 3")
    void thirdStudentGetsPositionThree() {
        fillEvent(10);
        service.joinWaitlist(EVENT, 10, 41L);
        service.joinWaitlist(EVENT, 10, 42L);

        service.joinWaitlist(EVENT, 10, 43L);

        assertThat(service.getMyRegistration(EVENT, 43L).waitlistPosition()).isEqualTo(3);
    }

    @Test
    @DisplayName("AC3: ordering follows joinedAt, not insertion order or id")
    void orderingFollowsJoinedAt() {
        fillEvent(10);
        // id 7 joined later than id 9, so id 9 is first in the queue
        repository.save(new Registration(7L, EVENT, 51L, RegistrationStatus.WAITLISTED, NOW.plusSeconds(60)));
        repository.save(new Registration(9L, EVENT, 52L, RegistrationStatus.WAITLISTED, NOW));

        assertThat(service.getMyRegistration(EVENT, 52L).waitlistPosition()).isEqualTo(1);
        assertThat(service.getMyRegistration(EVENT, 51L).waitlistPosition()).isEqualTo(2);
    }

    @Test
    @DisplayName("AC3: equal joinedAt values are ordered by registration id")
    void equalTimestampsAreOrderedByRegistrationId() {
        fillEvent(10);
        repository.save(new Registration(30L, EVENT, 61L, RegistrationStatus.WAITLISTED, NOW));
        repository.save(new Registration(20L, EVENT, 62L, RegistrationStatus.WAITLISTED, NOW));

        assertThat(service.getMyRegistration(EVENT, 62L).waitlistPosition()).isEqualTo(1);
        assertThat(service.getMyRegistration(EVENT, 61L).waitlistPosition()).isEqualTo(2);
    }

    @Test
    @DisplayName("AC4: a student sees WAITLISTED status and the current queue position")
    void studentSeesWaitlistedStatusAndPosition() {
        fillEvent(10);
        Registration registration = service.joinWaitlist(EVENT, 10, 42L);

        MyRegistrationView view = service.getMyRegistration(EVENT, 42L);

        assertThat(view).isNotNull();
        assertThat(view.registrationId()).isEqualTo(registration.id());
        assertThat(view.eventId()).isEqualTo(EVENT);
        assertThat(view.status()).isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(view.waitlistPosition()).isEqualTo(1);
    }

    @Test
    @DisplayName("AC4: position moves up without gaps when an earlier waitlisted student leaves")
    void positionMovesUpWhenEarlierStudentLeaves() {
        fillEvent(10);
        Registration first = service.joinWaitlist(EVENT, 10, 41L);
        service.joinWaitlist(EVENT, 10, 42L);
        service.joinWaitlist(EVENT, 10, 43L);

        repository.save(first.withStatus(RegistrationStatus.CANCELLED));

        assertThat(service.getMyRegistration(EVENT, 42L).waitlistPosition()).isEqualTo(1);
        assertThat(service.getMyRegistration(EVENT, 43L).waitlistPosition()).isEqualTo(2);
    }

    @Test
    @DisplayName("AC4: a CONFIRMED student has no queue position")
    void confirmedStudentHasNoPosition() {
        fillEvent(10);

        MyRegistrationView view = service.getMyRegistration(EVENT, 1001L);

        assertThat(view.status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(view.waitlistPosition()).isNull();
    }

    @Test
    @DisplayName("AC4: a student without a registration gets REGISTRATION_NOT_FOUND")
    void unknownStudentIsNotFound() {
        assertThatThrownBy(() -> service.getMyRegistration(EVENT, 99L))
                .isInstanceOf(RegistrationNotFoundException.class);
    }

    @Test
    @DisplayName("AC5: joining twice while WAITLISTED is rejected and creates no record")
    void duplicateWaitlistedRegistrationIsRejected() {
        fillEvent(10);
        service.joinWaitlist(EVENT, 10, 42L);
        int before = repository.findByEventId(EVENT).size();

        assertThatThrownBy(() -> service.joinWaitlist(EVENT, 10, 42L))
                .isInstanceOf(DuplicateRegistrationException.class);
        assertThat(repository.findByEventId(EVENT)).hasSize(before);
    }

    @Test
    @DisplayName("AC5: a CONFIRMED student cannot also join the waiting list")
    void confirmedStudentCannotJoinWaitlist() {
        fillEvent(10);

        assertThatThrownBy(() -> service.joinWaitlist(EVENT, 10, 1001L))
                .isInstanceOf(DuplicateRegistrationException.class);
    }

    @Test
    @DisplayName("BR-6: a student whose registration was cancelled may join again at the end of the queue")
    void cancelledStudentMayRejoinAtTheEnd() {
        fillEvent(10);
        Registration old = service.joinWaitlist(EVENT, 10, 42L);
        service.joinWaitlist(EVENT, 10, 43L);
        repository.save(old.withStatus(RegistrationStatus.CANCELLED));

        Registration again = service.joinWaitlist(EVENT, 10, 42L);

        assertThat(again.id()).isNotEqualTo(old.id());
        assertThat(service.getMyRegistration(EVENT, 42L).waitlistPosition()).isEqualTo(2);
    }

    @Test
    @DisplayName("AC6 boundary: the last free waiting-list slot (limit - 1 used) is still accepted")
    void lastFreeSlotIsAccepted() {
        fillEvent(10); // limit = 50% of 10 = 5
        for (long s = 1; s <= 4; s++) {
            service.joinWaitlist(EVENT, 10, s);
        }

        Registration fifth = service.joinWaitlist(EVENT, 10, 5L);

        assertThat(service.getMyRegistration(EVENT, fifth.studentId()).waitlistPosition()).isEqualTo(5);
    }

    @Test
    @DisplayName("AC6: when the approved limit (50% of capacity) is reached, WAITLIST_FULL is returned")
    void waitlistFullWhenLimitReached() {
        fillEvent(10);
        for (long s = 1; s <= 5; s++) {
            service.joinWaitlist(EVENT, 10, s);
        }
        int before = repository.findByEventId(EVENT).size();

        assertThatThrownBy(() -> service.joinWaitlist(EVENT, 10, 6L))
                .isInstanceOf(WaitlistFullException.class);
        assertThat(repository.findByEventId(EVENT)).hasSize(before);
    }

    @Test
    @DisplayName("AC6: odd capacity rounds the limit down (capacity 5 -> 2 places)")
    void oddCapacityRoundsLimitDown() {
        fillEvent(5);
        service.joinWaitlist(EVENT, 5, 1L);
        service.joinWaitlist(EVENT, 5, 2L);

        assertThatThrownBy(() -> service.joinWaitlist(EVENT, 5, 3L))
                .isInstanceOf(WaitlistFullException.class);
    }

    @Test
    @DisplayName("AC7: waiting-list registrations do not increase the confirmed count")
    void waitlistDoesNotIncreaseConfirmedCount() {
        fillEvent(10);
        assertThat(service.confirmedCount(EVENT)).isEqualTo(10);

        service.joinWaitlist(EVENT, 10, 41L);
        service.joinWaitlist(EVENT, 10, 42L);

        assertThat(service.confirmedCount(EVENT)).isEqualTo(10);
    }

    @Test
    @DisplayName("Decision table R3: an event with free seats cannot be waitlisted")
    void eventWithFreeSeatsCannotBeWaitlisted() {
        fillEvent(9);

        assertThatThrownBy(() -> service.joinWaitlist(EVENT, 10, 42L))
                .isInstanceOf(EventNotFullException.class);
    }

    @Test
    @DisplayName("Registrations of other events do not affect the queue")
    void otherEventsDoNotAffectQueue() {
        fillEvent(10);
        repository.save(Registration.newRegistration(2L, 77L, RegistrationStatus.WAITLISTED, NOW.minusSeconds(10)));

        service.joinWaitlist(EVENT, 10, 42L);

        assertThat(service.getMyRegistration(EVENT, 42L).waitlistPosition()).isEqualTo(1);
    }
}
