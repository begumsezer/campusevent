

package com.campusevents.backend.event;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
@Profile("!postgres & !b17-db")
public class InMemoryEventRepository implements EventRepository {

    private final Map<Long, Event> events =
            new ConcurrentHashMap<>();

    private final AtomicLong idGenerator =
            new AtomicLong(1);

    @Override
    public Event save(Event event) {

        if (event.getId() == null) {
            event.setId(idGenerator.getAndIncrement());
        }

        events.put(event.getId(), event);

        return event;
    }

    @Override
    public Optional<Event> findById(Long id) {

        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(events.get(id));
    }

    @Override
    public List<Event> findAll() {

        return List.copyOf(events.values());
    }

    @Override
    public List<Event> findByOrganizerId(Long organizerId) {

        return events.values()
                .stream()
                .filter(event -> Objects.equals(
                        event.getOrganizerId(),
                        organizerId))
                .toList();
    }
}
