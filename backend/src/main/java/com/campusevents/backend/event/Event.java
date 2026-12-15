

package com.campusevents.backend.event;

import java.time.Instant;
import java.util.Objects;

public class Event {

    private static final int MIN_CAPACITY = 1;
    private static final int MAX_CAPACITY = 5000;

    private Long id;
    private Long organizerId;
    private String title;
    private String description;
    private int capacity;
    private Instant registrationOpensAt;
    private Instant registrationClosesAt;
    private Instant startsAt;
    private Instant endsAt;
    private Instant cancellationDeadline;
    private volatile EventStatus status;
    private String reservedGroup;
    private int reservedCapacity;
    private Instant reservationReleaseAt;
    public Event(
            Long id,
            Long organizerId,
            String title,
            String description,
            int capacity,
            Instant registrationOpensAt,
            Instant registrationClosesAt,
            Instant startsAt,
            Instant endsAt,
            Instant cancellationDeadline) {
        validateCapacity(capacity);

        validateDates(
                registrationOpensAt,
                registrationClosesAt,
                startsAt,
                endsAt,
                cancellationDeadline
        );

        this.id = id;
        this.organizerId = organizerId;
        this.title = title;
        this.description = description;
        this.capacity = capacity;
        this.registrationOpensAt = registrationOpensAt;
        this.registrationClosesAt = registrationClosesAt;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.cancellationDeadline = cancellationDeadline;
        this.status = EventStatus.DRAFT;
    }

    static Event restore(
            Long id,
            Long organizerId,
            String title,
            String description,
            int capacity,
            Instant registrationOpensAt,
            Instant registrationClosesAt,
            Instant startsAt,
            Instant endsAt,
            Instant cancellationDeadline,
            EventStatus status) {

        Event event = new Event(
                id,
                organizerId,
                title,
                description,
                capacity,
                registrationOpensAt,
                registrationClosesAt,
                startsAt,
                endsAt,
                cancellationDeadline
        );

        event.status = Objects.requireNonNull(
                status,
                "Event status is required."
        );

        return event;
    }


    static Event restore(
         Long id,
         Long organizerId,
         String title,
         String description,
         int capacity,
         Instant registrationOpensAt,
         Instant registrationClosesAt,
         Instant startsAt,
         Instant endsAt,
         Instant cancellationDeadline,
         EventStatus status,
         String reservedGroup,
         int reservedCapacity,
         Instant reservationReleaseAt) {

     Event event = restore(
             id,
             organizerId,
             title,
             description,
             capacity,
             registrationOpensAt,
             registrationClosesAt,
             startsAt,
             endsAt,
             cancellationDeadline,
             status
     );
     event.reservedGroup = reservedGroup;
     event.reservedCapacity = reservedCapacity;
     event.reservationReleaseAt = reservationReleaseAt;
     return event;
 }

 public synchronized void configureReservedCapacity(
         String reservedGroup,
         Integer reservedSeats,
         Integer reservedPercentage,
         Instant reservationReleaseAt) {

     if (status == EventStatus.CANCELLED || status == EventStatus.COMPLETED) {
         throw new IllegalStateException(
                 "Reserved capacity cannot be configured for cancelled or completed events."
         );
     }

     int resolvedSeats = ReservedCapacityPolicy.resolveReservedSeats(
             this.capacity,
             reservedSeats,
             reservedPercentage
     );

     ReservedCapacityPolicy.validate(
             this.capacity,
             reservedGroup,
             resolvedSeats,
             reservationReleaseAt,
             this.startsAt
     );

     if (resolvedSeats == 0) {
         this.reservedGroup = null;
         this.reservedCapacity = 0;
         this.reservationReleaseAt = null;
     } else {
         this.reservedGroup = reservedGroup.trim();
         this.reservedCapacity = resolvedSeats;
         this.reservationReleaseAt = reservationReleaseAt;
     }
 }

    public synchronized void update(
            String title,
            String description,
            int capacity,
            Instant registrationOpensAt,
            Instant registrationClosesAt,
            Instant startsAt,
            Instant endsAt,
            Instant cancellationDeadline) {

        if (status != EventStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft events can be edited."
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Event title is required."
            );
        }

        validateCapacity(capacity);

        validateDates(
                registrationOpensAt,
                registrationClosesAt,
                startsAt,
                endsAt,
                cancellationDeadline
        );

        this.title = title.trim();
        this.description = description;
        this.capacity = capacity;
        this.registrationOpensAt = registrationOpensAt;
        this.registrationClosesAt = registrationClosesAt;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.cancellationDeadline = cancellationDeadline;
    }

    public synchronized void publish(Instant now) {

        if (status != EventStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft events can be published."
            );
        }

        if (!now.isBefore(registrationClosesAt)) {
            throw new IllegalStateException(
                    "Cannot publish an event after registration closes."
            );
        }

        this.status = EventStatus.PUBLISHED;
    }

    public synchronized boolean closeRegistrationIfDue(
            Instant now) {

        if (status == EventStatus.PUBLISHED
                && !now.isBefore(registrationClosesAt)) {

            this.status = EventStatus.REGISTRATION_CLOSED;
            return true;
        }

        return false;
    }

    public synchronized boolean completeIfDue(
            Instant now) {

        if ((status == EventStatus.PUBLISHED
                || status == EventStatus.REGISTRATION_CLOSED)
                && !now.isBefore(endsAt)) {

            this.status = EventStatus.COMPLETED;
            return true;
        }

        return false;
    }

    public synchronized boolean cancel() {

        if (status == EventStatus.CANCELLED) {
            return false;
        }

        if (status == EventStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Completed events cannot be cancelled."
            );
        }

        this.status = EventStatus.CANCELLED;

        return true;
    }

    public synchronized boolean changeCapacity(
            int newCapacity,
            long occupiedCount) {

        validateCapacity(newCapacity);

        if (occupiedCount < 0) {

            throw new IllegalArgumentException(
                    "Occupied seat count cannot be negative."
            );
        }

        if (status == EventStatus.CANCELLED
                || status == EventStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Capacity cannot be changed for cancelled or completed events."
            );
        }

        if (newCapacity < occupiedCount) {

            throw new CapacityBelowConfirmedException(
                    newCapacity,
                    occupiedCount
            );
        }

        if (this.capacity == newCapacity) {
            return false;
        }

        if (newCapacity < this.reservedCapacity) {
         throw new IllegalArgumentException(
                 "Event capacity cannot be reduced below reserved capacity."
         );
     }
        this.capacity = newCapacity;

        return true;
    }

    private static void validateCapacity(int capacity) {

        if (capacity < MIN_CAPACITY
                || capacity > MAX_CAPACITY) {

            throw new IllegalArgumentException(
                    "Capacity must be between 1 and 5000."
            );
        }
    }

    private static void validateDates(
            Instant registrationOpensAt,
            Instant registrationClosesAt,
            Instant startsAt,
            Instant endsAt,
            Instant cancellationDeadline) {

        if (registrationOpensAt == null
                || registrationClosesAt == null
                || startsAt == null
                || endsAt == null
                || cancellationDeadline == null) {

            throw new IllegalArgumentException(
                    "Event dates must not be null."
            );
        }

        if (!registrationOpensAt.isBefore(
                registrationClosesAt)) {

            throw new IllegalArgumentException(
                    "Registration must open before it closes."
            );
        }

        if (registrationClosesAt.isAfter(startsAt)) {

            throw new IllegalArgumentException(
                    "Registration must close before or at event start."
            );
        }

        if (!startsAt.isBefore(endsAt)) {

            throw new IllegalArgumentException(
                    "Event must start before it ends."
            );
        }

        if (cancellationDeadline.isAfter(startsAt)) {

            throw new IllegalArgumentException(
                    "Cancellation deadline cannot be after event start."
            );
        }
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizerId() {
        return organizerId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getCapacity() {
        return capacity;
    }

    public Instant getRegistrationOpensAt() {
        return registrationOpensAt;
    }

    public Instant getRegistrationClosesAt() {
        return registrationClosesAt;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Instant getCancellationDeadline() {
        return cancellationDeadline;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setId(Long id) {
        this.id = id;
    }
    public String getReservedGroup() {
     return reservedGroup;
    }

    public int getReservedCapacity() {
        return reservedCapacity;
    }

    public Instant getReservationReleaseAt() {
       return reservationReleaseAt;
     }
}
