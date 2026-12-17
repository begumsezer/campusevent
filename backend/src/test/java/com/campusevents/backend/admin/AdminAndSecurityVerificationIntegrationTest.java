package com.campusevents.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.campusevents.backend.audit.AuditLogRepository;
import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AdminAndSecurityVerificationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EventService eventService;
    @Autowired private AuditLogRepository auditLogRepository;

    private User admin;
    private User organizer1;
    private User organizer2;
    private User student;
    private String adminToken;
    private String organizer1Token;
    private String organizer2Token;
    private String studentToken;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(new User(
                null, "admin@mcbu.edu.tr", passwordEncoder.encode("AdminPass123!"), "System Admin", Role.ADMIN, true));
        organizer1 = userRepository.save(new User(
                null, "org1@mcbu.edu.tr", passwordEncoder.encode("OrgPass123!"), "Organizer One", Role.ORGANIZER, true));
        organizer2 = userRepository.save(new User(
                null, "org2@mcbu.edu.tr", passwordEncoder.encode("OrgPass456!"), "Organizer Two", Role.ORGANIZER, true));
        student = userRepository.save(new User(
                null, "student@mcbu.edu.tr", passwordEncoder.encode("StudentPass123!"), "Student User", Role.STUDENT, true));

        adminToken = jwtService.generateToken(admin.getEmail(), Role.ADMIN);
        organizer1Token = jwtService.generateToken(organizer1.getEmail(), Role.ORGANIZER);
        organizer2Token = jwtService.generateToken(organizer2.getEmail(), Role.ORGANIZER);
        studentToken = jwtService.generateToken(student.getEmail(), Role.STUDENT);
    }

    @Test
    void adminCanListOrganizersWithoutExposingPasswordHashes() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/admin/organizers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("ORGANIZER"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("org1@mcbu.edu.tr", "org2@mcbu.edu.tr");
        assertThat(body).doesNotContain("passwordHash", "$2a$", "$2b$", "OrgPass123!");
    }

    @Test
    void adminDeactivatingOrganizerBlocksProtectedOrganizerOperationsAndWritesAuditLog() throws Exception {
        // Deactivate organizer1
        mockMvc.perform(patch("/api/admin/organizers/{id}/status", organizer1.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Inactive organizer cannot access protected organizer endpoints even with an existing valid JWT
        mockMvc.perform(get("/api/organizer/events")
                        .header("Authorization", "Bearer " + organizer1Token))
                .andExpect(status().isForbidden());

        // Audit log records the administrative action with actor, timestamp, entity, and states
        var logs = auditLogRepository.findByEntity("USER", organizer1.getId());
        assertThat(logs).anySatisfy(entry -> {
            assertThat(entry.actorId()).isEqualTo(admin.getId());
            assertThat(entry.actionType()).isEqualTo("ORGANIZER_DEACTIVATED");
            assertThat(entry.oldState()).isEqualTo("ACTIVE");
            assertThat(entry.newState()).isEqualTo("INACTIVE");
            assertThat(entry.timestamp()).isNotNull();
        });

        // Reactivate organizer1
        mockMvc.perform(patch("/api/admin/organizers/{id}/status", organizer1.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // Active organizer can access protected organizer endpoints again
        mockMvc.perform(get("/api/organizer/events")
                        .header("Authorization", "Bearer " + organizer1Token))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsNonOrganizerTargetsAndNonAdminRoles() throws Exception {
        // Student cannot access admin endpoints
        mockMvc.perform(get("/api/admin/organizers")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Organizer cannot access admin endpoints
        mockMvc.perform(patch("/api/admin/organizers/{id}/status", organizer2.getId())
                        .header("Authorization", "Bearer " + organizer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isForbidden());

        // Unauthenticated requests are rejected
        mockMvc.perform(get("/api/admin/organizers"))
                .andExpect(status().isUnauthorized());

        // Admin cannot toggle a student account via organizer endpoint
        mockMvc.perform(patch("/api/admin/organizers/{id}/status", student.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void securityVerificationRejectsInvalidExpiredTokensCrossOrganizerModificationAndSpoofedIds() throws Exception {
        // Invalid token rejected
        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        // Expired token rejected
        Clock pastClock = Clock.fixed(Instant.now().minusSeconds(7200), ZoneOffset.UTC);
        JwtService expiredJwtService = new JwtService(
                "campusevents-dev-jwt-secret-key-at-least-32-chars!!", 60L, pastClock);
        String expiredToken = expiredJwtService.generateToken(admin.getEmail(), Role.ADMIN);
        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        // Student cannot access organizer endpoints (403)
        mockMvc.perform(get("/api/organizer/events")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Organizer2 cannot cancel Organizer1's event even if passing spoofed userId query param
        Instant now = Instant.now();
        Event event = eventService.createEvent(
                organizer1.getId(), "Protected Event", "Desc", 20,
                now.minusSeconds(3600), now.plusSeconds(3600),
                now.plusSeconds(14400), now.plusSeconds(18000), now.plusSeconds(3600));
        eventService.publishEvent(event.getId(), organizer1.getId(), now);

        mockMvc.perform(post("/api/organizer/events/{id}/cancel", event.getId())
                        .param("organizerId", organizer1.getId().toString())
                        .header("Authorization", "Bearer " + organizer2Token))
                .andExpect(status().isForbidden());

        // BCrypt cost factor >= 10
        assertThat(admin.getPasswordHash()).matches("^\\$2[aby]\\$(1[0-9]|[2-9][0-9])\\$.*");
    }
}