

package com.campusevents.backend.event;

import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

import org.springframework.stereotype.Service;

@Service
public class EventCapacityService {

    private final RegistrationRepository registrationRepository;

    public EventCapacityService(
            RegistrationRepository registrationRepository) {

        this.registrationRepository = registrationRepository;
    }

    public long occupiedCount(long eventId) {

        return registrationRepository.findByEventId(eventId)
                .stream()
                .filter(registration ->
                        occupiesSeat(registration.status()))
                .count();
    }

    public long confirmedCount(long eventId) {

        return registrationRepository.findByEventId(eventId)
                .stream()
                .filter(registration ->
                        registration.status()
                                == RegistrationStatus.CONFIRMED)
                .count();
    }

    public int remainingSeats(Event event) {

        return (int) Math.max(
                0L,
                event.getCapacity()
                        - occupiedCount(event.getId())
        );
    }

    public boolean isFull(Event event) {
        return remainingSeats(event) == 0;
    }

    private boolean occupiesSeat(
            RegistrationStatus status) {

        return status == RegistrationStatus.CONFIRMED
                || status == RegistrationStatus.ATTENDED
                || status == RegistrationStatus.NO_SHOW;
    }
}
