package com.campusevents.backend.admin;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;

public record OrganizerAccountResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        boolean active
) {
    public static OrganizerAccountResponse from(User user) {
        return new OrganizerAccountResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive()
        );
    }
}