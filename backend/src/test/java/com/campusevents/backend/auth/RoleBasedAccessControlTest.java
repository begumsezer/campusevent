package com.campusevents.backend.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class RoleBasedAccessControlTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void studentToken_accessingOrganizerEndpoint_returns403() throws Exception {
        String studentToken = jwtService.generateToken("ali@mcbu.edu.tr", Role.STUDENT);

        mockMvc.perform(get("/api/organizer/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentToken_accessingAdminEndpoint_returns403() throws Exception {
        String studentToken = jwtService.generateToken("ali@mcbu.edu.tr", Role.STUDENT);

        mockMvc.perform(get("/api/admin/audit")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerToken_accessingAdminEndpoint_returns403() throws Exception {
        String organizerToken = jwtService.generateToken("kulup1@mcbu.edu.tr", Role.ORGANIZER);

        mockMvc.perform(get("/api/admin/audit")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizer_modifyingAnotherOrganizersEvent_returns403() throws Exception {
        String organizer1Token = jwtService.generateToken("kulup1@mcbu.edu.tr", Role.ORGANIZER);

        mockMvc.perform(put("/api/organizer/events/kulup2@mcbu.edu.tr")
                        .header("Authorization", "Bearer " + organizer1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizer_modifyingOwnEvent_returns200() throws Exception {
        String organizer1Token = jwtService.generateToken("kulup1@mcbu.edu.tr", Role.ORGANIZER);

        mockMvc.perform(put("/api/organizer/events/kulup1@mcbu.edu.tr")
                        .header("Authorization", "Bearer " + organizer1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("updated"));
    }

    @Test
    void authorizedRoles_accessingAllowedEndpoints_return200() throws Exception {
        String studentToken = jwtService.generateToken("ali@mcbu.edu.tr", Role.STUDENT);
        String organizerToken = jwtService.generateToken("kulup1@mcbu.edu.tr", Role.ORGANIZER);
        String adminToken = jwtService.generateToken("admin@mcbu.edu.tr", Role.ADMIN);

        mockMvc.perform(get("/api/student/profile")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/organizer/dashboard")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/audit")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}