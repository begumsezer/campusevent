package com.campusevents.registration;

import java.util.List;
import java.util.Optional;

/**
 * Storage port for registrations. The in-memory implementation is used until the
 * PostgreSQL/JPA persistence layer is added; callers depend only on this interface.
 */
public interface RegistrationRepository {

    List<Registration> findByEventId(long eventId);

    List<Registration> findByStudentId(long studentId);

    Optional<Registration> findById(long id);

    /** Inserts the registration (assigning an id when it has none) or replaces the one with the same id. */
    Registration save(Registration registration);

    /** Applies status changes to existing registrations as a single update. */
    void updateStatuses(List<Registration> changes);
}
