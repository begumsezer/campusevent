

package com.campusevents.backend.event;

import java.util.List;
import java.util.Optional;

public interface EventRepository {

    Event save(Event event);

    Optional<Event> findById(Long id);

    default Optional<Event> findByIdForUpdate(Long id) {
        return findById(id);
    }

    List<Event> findAll();

    List<Event> findByOrganizerId(Long organizerId);

}
