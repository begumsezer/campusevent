package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;
import com.campusevents.backend.event.InMemoryEventRepository;
import com.campusevents.registration.InMemoryRegistrationRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistPolicy;
import com.campusevents.waitlist.WaitlistService;

class RegistrationCancellationServiceTest {

        private static final Instant DEADLINE = Instant.parse("2026-12-20T10:00:00Z");
        private static final Instant STARTS_AT = Instant.parse("2026-12-20T15:00:00Z");
        private static final Instant ENDS_AT = Instant.parse("2026-12-20T17:00:00Z");

        @Test
        void studentCanCancelConfirmedOneSecondBeforeDeadline() {
                Fixture f = fixtureAt(DEADLINE.minusSeconds(1));
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));

                f.registrationService.cancel(confirmed.id(), 10L, RegistrationStatus.CONFIRMED);

                assertThat(f.registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
                long confirmedCount = WaitlistPolicy.countByStatus(
                                f.registrations.findByEventId(f.event.getId()), RegistrationStatus.CONFIRMED);
                assertThat(f.event.getCapacity() - confirmedCount).isEqualTo(f.event.getCapacity());
        }

        @Test
        void studentCancellationExactlyAtDeadlineThrowsDeadlinePassed() {
                Fixture f = fixtureAt(DEADLINE);
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));

                assertThatThrownBy(() -> f.registrationService.cancel(confirmed.id(), 10L, RegistrationStatus.CONFIRMED))
                                .isInstanceOf(CancellationDeadlinePassedException.class);
                assertThat(f.registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CONFIRMED);
        }

        @Test
        void studentCancellationAfterDeadlineThrowsDeadlinePassed() {
                Fixture f = fixtureAt(DEADLINE.plusSeconds(1));
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));

                assertThatThrownBy(() -> f.registrationService.cancel(confirmed.id(), 10L, RegistrationStatus.CONFIRMED))
                                .isInstanceOf(CancellationDeadlinePassedException.class);
        }

        @Test
        void waitlistedStudentCanLeaveAfterDeadlineBeforeEventStartsAndPositionsRecalculate() {
                Fixture f = fixtureAt(DEADLINE.plusSeconds(3600));
                Registration first = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 11L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(300)));
                Registration second = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 12L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(200)));

                f.registrationService.cancel(first.id(), 11L, RegistrationStatus.WAITLISTED);

                assertThat(f.registrations.findById(first.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
                var updated = f.registrations.findByEventId(f.event.getId());
                assertThat(WaitlistPolicy.positionOf(second, updated)).hasValue(1);
        }

        @Test
        void waitlistedStudentCannotLeaveAtOrAfterEventStart() {
                Fixture f = fixtureAt(STARTS_AT);
                Registration waiting = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 11L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(300)));

                assertThatThrownBy(() -> f.registrationService.cancel(waiting.id(), 11L, RegistrationStatus.WAITLISTED))
                                .isInstanceOf(ResponseStatusException.class)
                                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        }

        @Test
        void repeatedCancellationDoesNotPromoteSecondWaitlistedStudent() {
                Fixture f = fixtureAt(DEADLINE.minusSeconds(60));
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));
                Registration wait1 = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 11L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(500)));
                Registration wait2 = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 12L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(400)));

                f.registrationService.cancel(confirmed.id(), 10L, RegistrationStatus.CONFIRMED);
                f.registrationService.cancel(confirmed.id(), 10L, RegistrationStatus.CONFIRMED);

                assertThat(f.registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
                assertThat(f.registrations.findById(wait1.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CONFIRMED);
                assertThat(f.registrations.findById(wait2.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.WAITLISTED);
        }

        @Test
        void organizerCanCancelAfterStudentDeadlineBeforeStartAndTriggersPromotion() {
                Fixture f = fixtureAt(DEADLINE.plusSeconds(3600));
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));
                Registration waiting = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 11L, RegistrationStatus.WAITLISTED, DEADLINE.minusSeconds(500)));

                f.organizerCancellationService.cancelRegistration(f.event.getId(), 1L, confirmed.id());

                assertThat(f.registrations.findById(confirmed.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CANCELLED);
                assertThat(f.registrations.findById(waiting.id()).orElseThrow().status())
                                .isEqualTo(RegistrationStatus.CONFIRMED);
        }

        @Test
        void anotherOrganizerCannotCancelRegistration() {
                Fixture f = fixtureAt(DEADLINE.minusSeconds(60));
                Registration confirmed = f.registrations.save(
                                Registration.newRegistration(f.event.getId(), 10L, RegistrationStatus.CONFIRMED, DEADLINE.minusSeconds(600)));

                assertThatThrownBy(() -> f.organizerCancellationService.cancelRegistration(f.event.getId(), 999L, confirmed.id()))
                                .isInstanceOf(ResponseStatusException.class)
                                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN);
        }

        private Fixture fixtureAt(Instant now) {
                Clock clock = Clock.fixed(now, ZoneOffset.UTC);
                InMemoryEventRepository eventRepo = new InMemoryEventRepository();
                EventService eventService = new EventService(eventRepo);
                InMemoryRegistrationRepository regRepo = new InMemoryRegistrationRepository();
                WaitlistService waitlistService = new WaitlistService(regRepo, clock);
                RegistrationService regService = new RegistrationService(clock, eventService, regRepo, waitlistService, eventRepo);
                OrganizerCancellationService orgCancel = new OrganizerCancellationService(eventRepo, regRepo, regService, clock);

                Event event = eventService.createEvent(
                                1L, "AI Summit", "Annual event", 2,
                                DEADLINE.minusSeconds(7200),
                                DEADLINE.plusSeconds(7200),
                                STARTS_AT,
                                ENDS_AT,
                                DEADLINE);
                eventService.publishEvent(event.getId(), 1L, DEADLINE.minusSeconds(3600));
                return new Fixture(event, regRepo, regService, orgCancel);
        }

        private record Fixture(
                        Event event,
                        InMemoryRegistrationRepository registrations,
                        RegistrationService registrationService,
                        OrganizerCancellationService organizerCancellationService) {
        }
}