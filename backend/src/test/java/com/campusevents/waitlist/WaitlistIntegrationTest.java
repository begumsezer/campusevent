package com.campusevents.waitlist;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.campusevents.backend.BackendApplication;
import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

/**
 * Integration test through the full Spring context: a full event, three students join the waiting list,
 * the third sees WAITLISTED at position 3 over HTTP, and the limit is enforced (SCRUM-33).
 */
@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WaitlistIntegrationTest {

    private static final long EVENT = 500L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WaitlistService waitlistService;

    @Autowired
    private RegistrationRepository repository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository users;

    private String studentToken(long id) {
        String email = "student" + id + "@mcbu.edu.tr";
        users.save(new User(id, email, "unused", "Test Student", Role.STUDENT, true));
        return jwtService.generateToken(email, Role.STUDENT);
    }

    @Test
    void thirdStudentSeesPositionThreeAndLimitIsEnforced() throws Exception {
        int capacity = 6; // waiting-list limit = 3
        for (int i = 1; i <= capacity; i++) {
            repository.save(Registration.newRegistration(EVENT, 2000 + i, RegistrationStatus.CONFIRMED,
                    Instant.parse("2026-12-01T09:00:00Z")));
        }

        waitlistService.joinWaitlist(EVENT, capacity, 1L);
        waitlistService.joinWaitlist(EVENT, capacity, 2L);
        waitlistService.joinWaitlist(EVENT, capacity, 3L);

        mockMvc.perform(get("/api/events/{id}/registrations/me", EVENT)
                        .header("Authorization", "Bearer " + studentToken(3))
                        .header("X-Student-Id", "2001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITLISTED"))
                .andExpect(jsonPath("$.waitlistPosition").value(3));

        mockMvc.perform(get("/api/events/{id}/registrations/me", EVENT)
                        .header("Authorization", "Bearer " + studentToken(2001)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.waitlistPosition").doesNotExist());

        assertThatThrownBy(() -> waitlistService.joinWaitlist(EVENT, capacity, 4L))
                .isInstanceOf(WaitlistFullException.class);
    }

    @Test
    void unknownStudentGets404() throws Exception {
        mockMvc.perform(get("/api/events/{id}/registrations/me", EVENT)
                        .header("Authorization", "Bearer " + studentToken(999))
                        .header("X-Student-Id", "3"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REGISTRATION_NOT_FOUND"));
    }
}
