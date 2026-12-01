package com.campusevents.backend.auth;

import java.time.Clock;

public class JwtService {

    public JwtService(String secret, long expirationSeconds, Clock clock) {
        // Not implemented yet (TDD Reject phase)
    }

    public String generateToken(String email, Role role) {
        return "";
    }

    public boolean isTokenValid(String token) {
        return false;
    }

    public String extractEmail(String token) {
        return null;
    }

    public Role extractRole(String token) {
        return null;
    }
}