package com.campusevents.backend.registration;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.audit.AuditLogService;
import com.campusevents.backend.event.EventLookup;
import com.campusevents.backend.event.EventRepository;
import com.campusevents.backend.event.EventSnapshot;
import com.campusevents.backend.event.EventStatus;
import com.campusevents.backend.notification.NotificationStore;
import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistPolicy;
import com.campusevents.waitlist.WaitlistService;

@Service
public class RegistrationService {

        private static final Duration PROMOTION_CUTOFF = Duration.ofHours(2);

        private final Clock clock;
        private final EventLookup events;
        private final RegistrationRepository registrations;
        private final WaitlistService waitlist;
        private final EventRepository eventRepository;
        private final ConcurrentHashMap<Long, Object> registrationLocks = new ConcurrentHashMap<>();

        private RegistrationTransactions transactions;
        private NotificationStore notifications;
        private AuditLogService auditLogService;

        @Autowired(required = false)
        void enablePersistence(RegistrationTransactions transactions, NotificationStore notifications) {
                this.transactions = transactions;
                this.notifications = notifications;
        }

        @Autowired(required = false)
        void enableAudit(AuditLogService auditLogService) {
                this.auditLogService = auditLogService;
        }

        public RegistrationService(Clock clock, EventLookup events, RegistrationRepository registrations,
                        WaitlistService waitlist, EventRepository eventRepository) {
                this.clock = clock;
                this.events = events;
                this.registrations = registrations;
                this.waitlist = waitlist;
                this.eventRepository = eventRepository;
        }

        @Transactional
        public RegistrationResult register(Long eventId, Long studentId) {
                // In-memory tests still serialize inside forEvent. PostgreSQL holds the event row with SELECT FOR UPDATE
                // until this transaction commits, so concurrent registrations cannot pass the capacity check together.
                return forEvent(eventId, () -> {
                        eventRepository.findByIdForUpdate(eventId);
                        return registerWhileHoldingEventLock(eventId, studentId);
                });
        }

        public void cancel(long registrationId, long studentId, RegistrationStatus expectedStatus) {
                Registration registration = findOwnedRegistration(registrationId, studentId);
                forEvent(registration.eventId(), () -> {
                        Registration current = findOwnedRegistration(registrationId, studentId);
                        if (current.status() == RegistrationStatus.CANCELLED) {
                                return null;
                        }
                        if (current.status() != expectedStatus) {
                                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                                                "This registration can no longer be cancelled.");
                        }
                        EventSnapshot event = events.findById(current.eventId());
                        Instant now = clock.instant();
                        if (!StudentCancellationPolicy.isCancellableEventStatus(event.status())) {
                                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                                                "This registration can no longer be cancelled.");
                        }
                        if (expectedStatus == RegistrationStatus.CONFIRMED
                                        && !now.isBefore(event.cancellationDeadline())) {
                                throw new CancellationDeadlinePassedException();
                        }
                        if (expectedStatus == RegistrationStatus.WAITLISTED
                                        && !StudentCancellationPolicy.isWaitlistWithdrawalAllowed(
                                                        event.status(), event.startsAt(), now)) {
                                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                                                "Cannot leave the waiting list after the event has started.");
                        }

                        cancelAndPromote(current, event.capacity(), event.startsAt(), now, studentId,
                                        "REGISTRATION_CANCELLED");
                        return null;
                });
        }

        void cancelAndPromote(Registration current, Instant startsAt, Instant now) {
                cancelAndPromote(current, startsAt, now, current.studentId(), "REGISTRATION_CANCELLED");
        }

        void cancelAndPromote(Registration current, int capacity, Instant startsAt, Instant now) {
                cancelAndPromote(current, capacity, startsAt, now, current.studentId(), "REGISTRATION_CANCELLED");
        }

        void cancelAndPromote(Registration current, Instant startsAt, Instant now, long actorId, String actionType) {
                Integer capacity = isEligibleForPromotion(current, startsAt, now)
                                ? events.findById(current.eventId()).capacity()
                                : null;
                cancelAndPromote(current, capacity, startsAt, now, actorId, actionType);
        }

        private void cancelAndPromote(Registration current, Integer capacity, Instant startsAt, Instant now,
                        long actorId, String actionType) {
                Registration cancelled = current.withStatus(RegistrationStatus.CANCELLED);
                if (isEligibleForPromotion(current, startsAt, now)) {
                        List<Registration> eventRegistrations = registrations.findByEventId(current.eventId());
                        long remainingOccupied = WaitlistPolicy.occupiedCount(eventRegistrations) - 1;
                        var queue = WaitlistPolicy.queue(eventRegistrations);
                        if (capacity != null && remainingOccupied < capacity && !queue.isEmpty()) {
                                Registration promoted = queue.getFirst().withStatus(RegistrationStatus.CONFIRMED);
                                registrations.updateStatuses(List.of(cancelled, promoted));
                                recordAudit(actorId, actionType, current.id(), current.status(),
                                                RegistrationStatus.CANCELLED, now);
                                recordAudit(actorId, "WAITLIST_PROMOTED", promoted.id(),
                                                RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED, now);
                                notifyStudent(promoted.studentId(), "WAITLIST_PROMOTION",
                                                "Your waiting-list registration for event #" + current.eventId()
                                                                + " is now confirmed.");
                                return;
                        }
                }
                registrations.save(cancelled);
                recordAudit(actorId, actionType, current.id(), current.status(), RegistrationStatus.CANCELLED, now);
        }

        private boolean isEligibleForPromotion(Registration current, Instant startsAt, Instant now) {
                return current.status() == RegistrationStatus.CONFIRMED
                                && now.isBefore(startsAt.minus(PROMOTION_CUTOFF));
        }

        private void recordAudit(long actorId, String actionType, long registrationId,
                        RegistrationStatus oldStatus, RegistrationStatus newStatus, Instant now) {
                if (auditLogService != null) {
                        auditLogService.record(actorId, actionType, "REGISTRATION", registrationId,
                                        oldStatus.name(), newStatus.name(), now);
                }
        }

        void notifyStudent(long studentId, String type, String message) {
                if (notifications != null) notifications.record(studentId, type, message);
        }

        <T> T forEvent(long eventId, Supplier<T> change) {
                if (transactions != null) {
                        return transactions.forEvent(eventId, change);
                }
                synchronized (registrationLocks.computeIfAbsent(eventId, ignored -> new Object())) {
                        return change.get();
                }
        }

        private Registration findOwnedRegistration(long registrationId, long studentId) {
                return registrations.findById(registrationId)
                                .filter(registration -> registration.studentId() == studentId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found."));
        }

        private RegistrationResult registerWhileHoldingEventLock(Long eventId, Long studentId) {
                EventSnapshot event = events.findById(eventId);
                rejectIfOutsideRegistrationWindow(event);
                rejectIfAlreadyRegistered(eventId, studentId);
                long occupied = WaitlistPolicy.occupiedCount(registrations.findByEventId(eventId));
                if (occupied >= event.capacity()) {
                        // B10 owns the waiting list. A full event joins it instead of creating another CONFIRMED registration.
                        Registration waitlisted = waitlist.joinWaitlist(eventId, event.capacity(), studentId);
                        return new RegistrationResult(waitlisted, 0);
                }
                Registration registration = registrations.save(Registration.newRegistration(
                                eventId, studentId, RegistrationStatus.CONFIRMED, clock.instant()));
                int remainingSeats = event.capacity() - (int) occupied - 1;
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
                                .anyMatch(registration -> registration.studentId() == studentId
                                                && registration.status() != RegistrationStatus.CANCELLED);
                if (alreadyActive) {
                        throw new DuplicateRegistrationException(eventId, studentId);
                }
        }
}