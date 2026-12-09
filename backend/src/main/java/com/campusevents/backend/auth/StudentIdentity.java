package com.campusevents.backend.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class StudentIdentity {
    private final UserRepository users;

    public StudentIdentity(UserRepository users) {
        this.users = users;
    }

    public long requireId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return users.findByEmail(authentication.getName())
                .filter(user -> user.isActive() && user.getRole() == Role.STUDENT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Student access is required."))
                .getId();
    }
}
