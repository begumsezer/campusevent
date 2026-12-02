package com.campusevents.waitlist;

/** A student may only join the waiting list when every CONFIRMED seat is taken (decision table R3 vs R4). */
public class EventNotFullException extends RuntimeException {

    public static final String CODE = "EVENT_NOT_FULL";

    public EventNotFullException(long eventId) {
        super("Event " + eventId + " still has free seats; register as CONFIRMED instead");
    }
}
