package com.campusevents.waitlist;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationNotFoundException;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

/** Waiting-list rules (BR-4, SR-4). */
@Service
public class WaitlistService {

    private final RegistrationRepository repository;
    private final Clock clock;

    public WaitlistService(RegistrationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public synchronized Registration joinWaitlist(long eventId, int capacity, long studentId) {
        List<Registration> registrations = repository.findByEventId(eventId);
        for (Registration r : registrations) {
            if (r.studentId() == studentId && r.isActive()) {
                throw new DuplicateRegistrationException(eventId, studentId);
            }
        }
        long confirmed = registrations.stream().filter(r -> r.status() == RegistrationStatus.CONFIRMED).count();
        if (confirmed < capacity) {
            throw new EventNotFullException(eventId);
        }
        long waitlisted = registrations.stream().filter(r -> r.status() == RegistrationStatus.WAITLISTED).count();
        int limit = capacity / 2;
        if (waitlisted >= limit) {
            throw new WaitlistFullException(eventId, limit);
        }
        return repository.save(Registration.newRegistration(eventId, studentId, RegistrationStatus.WAITLISTED,
                clock.instant()));
    }

    public MyRegistrationView getMyRegistration(long eventId, long studentId) {
        List<Registration> registrations = repository.findByEventId(eventId);
        Registration mine = registrations.stream()
                .filter(r -> r.studentId() == studentId && r.isActive())
                .findFirst()
                .orElseThrow(() -> new RegistrationNotFoundException(eventId, studentId));
        Integer position = null;
        if (mine.status() == RegistrationStatus.WAITLISTED) {
            List<Registration> queue = registrations.stream()
                    .filter(r -> r.status() == RegistrationStatus.WAITLISTED)
                    .sorted(Comparator.comparing(Registration::joinedAt).thenComparing(Registration::id))
                    .toList();
            position = queue.indexOf(mine) + 1;
        }
        return new MyRegistrationView(mine.id(), eventId, mine.status(), position);
    }

    public long confirmedCount(long eventId) {
        return repository.findByEventId(eventId).stream()
                .filter(r -> r.status() == RegistrationStatus.CONFIRMED)
                .count();
    }
}
