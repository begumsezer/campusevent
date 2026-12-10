package com.campusevents.waitlist;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;

/**
 * Pure waiting-list rules from BR-4, kept free of Spring so they are easy to unit test and can be reused by
 * automatic promotion (BR-5 / SR-5), which needs the same FIFO order.
 */
public final class WaitlistPolicy {

    /** Approved limit: the waiting list may hold at most 50% of the event capacity (stakeholder decision, Q-5). */
    public static final int WAITLIST_PERCENT_OF_CAPACITY = 50;

    /** FIFO order: earliest joinedAt first; equal timestamps are ordered by registration id. */
    public static final Comparator<Registration> FIFO_ORDER =
            Comparator.comparing(Registration::joinedAt).thenComparing(Registration::id);

    private WaitlistPolicy() {
    }

    /**
     * Maximum number of WAITLISTED registrations for an event. Rounded down for odd capacities so the list
     * never exceeds 50% (rounding is still to be confirmed by the Product Owner, see SRS 6.3).
     */
    public static int maxWaitlistSize(int capacity) {
        return capacity * WAITLIST_PERCENT_OF_CAPACITY / 100;
    }

    /** WAITLISTED registrations of one event in FIFO order. */
    public static List<Registration> queue(Collection<Registration> registrationsOfEvent) {
        return registrationsOfEvent.stream()
                .filter(r -> r.status() == RegistrationStatus.WAITLISTED)
                .sorted(FIFO_ORDER)
                .toList();
    }

    /** 1-based queue position of the registration, or empty when it is not WAITLISTED. */
    public static OptionalInt positionOf(Registration registration, Collection<Registration> registrationsOfEvent) {
        List<Registration> queue = queue(registrationsOfEvent);
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).id().equals(registration.id())) {
                return OptionalInt.of(i + 1);
            }
        }
        return OptionalInt.empty();
    }

    public static long countByStatus(Collection<Registration> registrationsOfEvent, RegistrationStatus status) {
        return registrationsOfEvent.stream().filter(r -> r.status() == status).count();
    }

    /** A seat stays taken after attendance is recorded. CANCELLED and WAITLISTED do not take one. */
    public static boolean occupiesSeat(RegistrationStatus status) {
        return status == RegistrationStatus.CONFIRMED
                || status == RegistrationStatus.ATTENDED
                || status == RegistrationStatus.NO_SHOW;
    }

    public static long occupiedCount(Collection<Registration> registrationsOfEvent) {
        return registrationsOfEvent.stream().filter(r -> occupiesSeat(r.status())).count();
    }
}
