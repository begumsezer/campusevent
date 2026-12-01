package com.campusevents.backend.event;

import java.util.UUID;

public interface EventLookup {

	EventSnapshot findById(UUID eventId);
}
