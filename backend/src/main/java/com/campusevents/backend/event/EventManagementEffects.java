
package com.campusevents.backend.event;

import java.time.Instant;

public interface EventManagementEffects {

    void recordAudit(
            long actorId,
            String entityType,
            long entityId,
            String oldState,
            String newState,
            Instant timestamp
    );

    void notifyCancellation(
            long studentId,
            long eventId,
            String eventTitle,
            Instant timestamp
    );
}
