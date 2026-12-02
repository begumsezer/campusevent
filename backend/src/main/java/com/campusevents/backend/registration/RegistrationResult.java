package com.campusevents.backend.registration;

import com.campusevents.registration.Registration;

public record RegistrationResult(Registration registration, int remainingSeats) {
}
