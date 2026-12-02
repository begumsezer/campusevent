package com.campusevents.backend.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
class TestProtectedController {

    private final AuthorizationService authorizationService;

    TestProtectedController(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @GetMapping("/api/student/profile")
    ResponseEntity<Map<String, Object>> studentEndpoint(Authentication auth) {
        return ResponseEntity.ok(Map.of("user", auth.getName()));
    }

    @GetMapping("/api/organizer/dashboard")
    ResponseEntity<Map<String, Object>> organizerEndpoint(Authentication auth) {
        return ResponseEntity.ok(Map.of("user", auth.getName()));
    }

    @PutMapping("/api/organizer/events/{ownerEmail}")
    ResponseEntity<Map<String, Object>> modifyEvent(
            @PathVariable String ownerEmail,
            Authentication auth
    ) {
        authorizationService.verifyEventOwnership(ownerEmail, auth);
        return ResponseEntity.ok(Map.of("status", "updated", "owner", ownerEmail));
    }

    @GetMapping("/api/admin/audit")
    ResponseEntity<Map<String, Object>> adminEndpoint(Authentication auth) {
        return ResponseEntity.ok(Map.of("user", auth.getName()));
    }
}