package com.campusevents.waitlist;

import java.time.Clock;
import java.util.List;
import java.util.OptionalInt;

import org.springframework.stereotype.Service;

import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationNotFoundException;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

/**
 * Joining the waiting list and reading one's own queue position (SCRUM-33; BR-1, BR-4, SR-1, SR-4).
 *
 * <p>The registration flow of C2 calls {@link #joinWaitlist} when no CONFIRMED seat is left (decision table
 * R4/R5). The position is not stored: it is derived from the FIFO order each time, so it stays consecutive
 * after cancellations and promotions.</p>
 */
@Service
public class WaitlistService {

    private final RegistrationRepository repository;
    private final Clock clock;

    public WaitlistService(RegistrationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Adds the student to the event's waiting list.
     *
     * <p>{@code synchronized} keeps the check-then-insert atomic for the in-memory store. With PostgreSQL this
     * becomes the event-row lock of SR-2 (SELECT ... FOR UPDATE) plus the partial unique index of FS-1.</p>
     *
     * @throws DuplicateRegistrationException the student already has a CONFIRMED or WAITLISTED registration
     * @throws EventNotFullException          a CONFIRMED seat is still free
     * @throws WaitlistFullException          the waiting list already holds 50% of capacity
     */
    public synchronized Registration joinWaitlist(long eventId, int capacity, long studentId) {
        List<Registration> registrations = repository.findByEventId(eventId);

        boolean hasActive = registrations.stream().anyMatch(r -> r.studentId() == studentId && r.isActive());
        if (hasActive) {
            throw new DuplicateRegistrationException(eventId, studentId);
        }
        if (WaitlistPolicy.countByStatus(registrations, RegistrationStatus.CONFIRMED) < capacity) {
            throw new EventNotFullException(eventId);
        }
        int limit = WaitlistPolicy.maxWaitlistSize(capacity);
        if (WaitlistPolicy.countByStatus(registrations, RegistrationStatus.WAITLISTED) >= limit) {
            throw new WaitlistFullException(eventId, limit);
        }
        return repository.save(Registration.newRegistration(eventId, studentId, RegistrationStatus.WAITLISTED,
                clock.instant()));
    }

    /** The student's active registration with its status and, when WAITLISTED, its current queue position. */
    public MyRegistrationView getMyRegistration(long eventId, long studentId) {
        List<Registration> registrations = repository.findByEventId(eventId);
        Registration mine = registrations.stream()
                .filter(r -> r.studentId() == studentId && r.isActive())
                .findFirst()
                .orElseThrow(() -> new RegistrationNotFoundException(eventId, studentId));

        OptionalInt position = WaitlistPolicy.positionOf(mine, registrations);
        return new MyRegistrationView(mine.id(), eventId, mine.status(),
                position.isPresent() ? position.getAsInt() : null);
    }

    /** Number of CONFIRMED registrations; WAITLISTED ones never count towards capacity. */
    public long confirmedCount(long eventId) {
        return WaitlistPolicy.countByStatus(repository.findByEventId(eventId), RegistrationStatus.CONFIRMED);
    }
}
