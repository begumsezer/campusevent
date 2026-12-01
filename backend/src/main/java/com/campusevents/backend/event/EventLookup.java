package com.campusevents.backend.event;

public interface EventLookup {

	EventSnapshot findById(Long eventId);
}
