package com.campusevents.waitlist;

import java.time.Clock;

import org.springframework.stereotype.Service;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;

/** Waiting-list rules (BR-4, SR-4). Not implemented yet (TDD Red). */
@Service
public class WaitlistService {

    private final RegistrationRepository repository;
    private final Clock clock;

    public WaitlistService(RegistrationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public Registration joinWaitlist(long eventId, int capacity, long studentId) {
        return null;
    }

    public MyRegistrationView getMyRegistration(long eventId, long studentId) {
        return null;
    }

    public long confirmedCount(long eventId) {
        return 0;
    }
}
