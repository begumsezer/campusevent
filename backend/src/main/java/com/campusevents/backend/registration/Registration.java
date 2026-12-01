package com.campusevents.backend.registration;

import java.time.Instant;

public record Registration(Long id, RegistrationStatus status, Instant joinedAt) {
}
