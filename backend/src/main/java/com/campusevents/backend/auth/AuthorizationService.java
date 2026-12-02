package com.campusevents.backend.auth;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthorizationService {

    public void verifyEventOwnership(String eventOwnerEmail, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (isAdmin) {
            return;
        }

        String currentUserEmail = authentication.getName();
        if (eventOwnerEmail == null || !eventOwnerEmail.equalsIgnoreCase(currentUserEmail)) {
            throw new AccessDeniedException("Organizers can only modify their own events");
        }
    }
}