package com.campusevents.waitlist;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import com.campusevents.backend.BackendApplication;
import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.StudentIdentity;
import com.campusevents.registration.RegistrationNotFoundException;
import com.campusevents.registration.RegistrationStatus;

/** Web-layer tests for GET /api/events/{eventId}/registrations/me (SCRUM-33, AC4). */
@WithMockUser(roles = "STUDENT")
@WebMvcTest(WaitlistController.class)
@ContextConfiguration(classes = BackendApplication.class)
class WaitlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WaitlistService waitlistService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private StudentIdentity students;

    @Test
    void returnsWaitlistedStatusAndPosition() throws Exception {
        given(students.requireId(any())).willReturn(42L);
        given(waitlistService.getMyRegistration(1L, 42L))
                .willReturn(new MyRegistrationView(7L, 1L, RegistrationStatus.WAITLISTED, 3));

        mockMvc.perform(get("/api/events/1/registrations/me")
                        .with(user("student@mcbu.edu.tr").roles("STUDENT"))
                        .header("X-Student-Id", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationId").value(7))
                .andExpect(jsonPath("$.eventId").value(1))
                .andExpect(jsonPath("$.status").value("WAITLISTED"))
                .andExpect(jsonPath("$.waitlistPosition").value(3));
    }

    @Test
    void returns404WhenStudentHasNoRegistration() throws Exception {
        given(students.requireId(any())).willReturn(42L);
        given(waitlistService.getMyRegistration(1L, 42L))
                .willThrow(new RegistrationNotFoundException(1L, 42L));

        mockMvc.perform(get("/api/events/1/registrations/me")
                        .with(user("student@mcbu.edu.tr").roles("STUDENT"))
                        .header("X-Student-Id", "42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REGISTRATION_NOT_FOUND"));
    }
}
