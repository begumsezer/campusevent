

package com.campusevents.backend.event;

import java.time.Instant;

public class Event {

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
    private EventStatus status;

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

        if (capacity < 1 || capacity > 5000) {
            throw new IllegalArgumentException(
                    "Capacity must be between 1 and 5000."
            );
        }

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
}
