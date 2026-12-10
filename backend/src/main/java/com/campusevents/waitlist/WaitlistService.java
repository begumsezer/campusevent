package com.campusevents.waitlist;

import java.time.Clock;
import java.util.List;
import java.util.OptionalInt;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
    private final int waitlistPercentOfCapacity;

    /** Unit tests keep the approved 50% limit. */
    public WaitlistService(RegistrationRepository repository, Clock clock) {
        this(repository, clock, WaitlistPolicy.WAITLIST_PERCENT_OF_CAPACITY);
    }

    /**
     * @param waitlistPercentOfCapacity NFR-1 can raise this above 50 so a capacity-50 event can hold 150 waitlisted
     *                                  registrations. Production stays at {@link WaitlistPolicy#WAITLIST_PERCENT_OF_CAPACITY}.
     */
    @Autowired
    public WaitlistService(RegistrationRepository repository, Clock clock,
            @Value("${campusevents.waitlist.percent-of-capacity:50}") int waitlistPercentOfCapacity) {
        this.repository = repository;
        this.clock = clock;
        if (waitlistPercentOfCapacity < 0) {
            throw new IllegalArgumentException("Waitlist percent cannot be negative.");
        }
        this.waitlistPercentOfCapacity = waitlistPercentOfCapacity;
    }

    /**
     * Adds the student to the event's waiting list.
     *
     * <p>{@code synchronized} keeps the check-then-insert atomic for the in-memory store. With PostgreSQL this
     * becomes the event-row lock of SR-2 (SELECT ... FOR UPDATE) plus the partial unique index of FS-1.</p>
     *
     * @throws DuplicateRegistrationException the student already has a CONFIRMED or WAITLISTED registration
     * @throws EventNotFullException          a CONFIRMED seat is still free
     * @throws WaitlistFullException          the waiting list already holds its configured share of capacity (50% unless a test overrides it)
     */
    public synchronized Registration joinWaitlist(long eventId, int capacity, long studentId) {
        List<Registration> registrations = repository.findByEventId(eventId);

        boolean hasActive = registrations.stream()
                .anyMatch(r -> r.studentId() == studentId && r.status() != RegistrationStatus.CANCELLED);
        if (hasActive) {
            throw new DuplicateRegistrationException(eventId, studentId);
        }
        if (WaitlistPolicy.occupiedCount(registrations) < capacity) {
            throw new EventNotFullException(eventId);
        }
        int limit = capacity * waitlistPercentOfCapacity / 100;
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
