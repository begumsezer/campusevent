package com.campusevents.backend.auth;

import org.springframework.security.crypto.password.PasswordEncoder;

public class AuthService {

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        // Not implemented yet (TDD Reject phase)
    }

    public String login(String email, String rawPassword) {
        return "";
    }
}