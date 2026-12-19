package com.campusevents.backend.admin;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.audit.AuditLogService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

@Service
public class AdminOrganizerService {

    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public AdminOrganizerService(UserRepository userRepository, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<OrganizerAccountResponse> listOrganizers() {
        return userRepository.findByRole(Role.ORGANIZER).stream()
                .map(OrganizerAccountResponse::from)
                .toList();
    }

    @Transactional
    public OrganizerAccountResponse updateOrganizerStatus(Long adminId, Long organizerId, Boolean active) {
        if (active == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active status is required.");
        }

        User target = userRepository.findById(organizerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organizer account not found."));

        if (target.getRole() != Role.ORGANIZER) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Only organizer accounts can be managed through this endpoint."
            );
        }

        boolean previousActive = target.isActive();
        if (previousActive == active) {
            return OrganizerAccountResponse.from(target);
        }

        if (active) {
            target.activate();
        } else {
            target.deactivate();
        }

        User saved = userRepository.save(target);
        auditLogService.record(
                adminId,
                active ? "ORGANIZER_ACTIVATED" : "ORGANIZER_DEACTIVATED",
                "USER",
                saved.getId(),
                previousActive ? "ACTIVE" : "INACTIVE",
                active ? "ACTIVE" : "INACTIVE"
        );

        return OrganizerAccountResponse.from(saved);
    }
}