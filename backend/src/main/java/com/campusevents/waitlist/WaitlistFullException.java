package com.campusevents.waitlist;

/** BR-4 / SR-4: the waiting list already holds the maximum number of WAITLISTED registrations. */
public class WaitlistFullException extends RuntimeException {

    public static final String CODE = "WAITLIST_FULL";

    public WaitlistFullException(long eventId, int limit) {
        super("Waiting list of event " + eventId + " is full (limit " + limit + ")");
    }
}
