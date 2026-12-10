package com.campusevents.registration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Thread-safe in-memory registration store used when the postgres profile is off.
 * The postgres profile uses {@code PostgresRegistrationRepository} instead.
 */
@Repository
@Profile("!postgres")
public class InMemoryRegistrationRepository implements RegistrationRepository {

    private final Map<Long, Registration> registrations = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public synchronized List<Registration> findByEventId(long eventId) {
        List<Registration> result = new ArrayList<>();
        for (Registration registration : registrations.values()) {
            if (registration.eventId() == eventId) {
                result.add(registration);
            }
        }
        return result;
    }

    @Override
    public synchronized List<Registration> findByStudentId(long studentId) {
        return registrations.values().stream()
                .filter(registration -> registration.studentId() == studentId)
                .toList();
    }

    @Override
    public synchronized Optional<Registration> findById(long id) {
        return Optional.ofNullable(registrations.get(id));
    }

    @Override
    public synchronized void updateStatuses(List<Registration> changes) {
        List<Registration> updates = changes.stream().map(change -> {
            Registration current = registrations.get(change.id());
            if (current == null) {
                throw new IllegalArgumentException("Registration does not exist.");
            }
            return current.withStatus(change.status());
        }).toList();
        updates.forEach(update -> registrations.put(update.id(), update));
    }

    @Override
    public synchronized Registration save(Registration registration) {
        Registration stored = registration;
        if (registration.id() == null) {
            stored = registration.withId(sequence.incrementAndGet());
        } else {
            sequence.accumulateAndGet(registration.id(), Math::max);
        }
        registrations.put(stored.id(), stored);
        return stored;
    }
}
