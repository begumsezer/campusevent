package com.campusevents.backend.admin;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

@RestController
@RequestMapping("/api/admin/organizers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrganizerController {

    private final AdminOrganizerService adminOrganizerService;
    private final UserRepository userRepository;

    public AdminOrganizerController(AdminOrganizerService adminOrganizerService, UserRepository userRepository) {
        this.adminOrganizerService = adminOrganizerService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<OrganizerAccountResponse> getOrganizers(Authentication authentication) {
        requireAdmin(authentication);
        return adminOrganizerService.listOrganizers();
    }

    @PatchMapping("/{organizerId}/status")
    public OrganizerAccountResponse updateOrganizerStatus(
            @PathVariable Long organizerId,
            @RequestBody(required = false) OrganizerStatusUpdateRequest request,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        Boolean active = request != null ? request.active() : null;
        return adminOrganizerService.updateOrganizerStatus(admin.getId(), organizerId, active);
    }

    private User requireAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        User admin = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account not found."));
        if (!admin.isActive() || admin.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }
        return admin;
    }
}