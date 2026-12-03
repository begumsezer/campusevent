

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
