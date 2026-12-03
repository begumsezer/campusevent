package com.campusevents.backend.registration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RegistrationControllerTest {

	private static final String STUDENT_EMAIL = "student@mcbu.edu.tr";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EventService eventService;

	private String studentToken;

	@BeforeEach
	void setUp() {
		userRepository.save(new User(null, STUDENT_EMAIL, "hash", "Test Student", Role.STUDENT, true));
		studentToken = jwtService.generateToken(STUDENT_EMAIL, Role.STUDENT);
	}

	@Test
	void registersConfirmedAndReportsRemainingSeats() throws Exception {
		Event event = publishedEvent(2);

		mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("CONFIRMED"))
				.andExpect(jsonPath("$.eventId").value(event.getId()))
				.andExpect(jsonPath("$.remainingSeats").value(1));
	}

	@Test
	void rejectsASecondRegistrationByTheSameStudent() throws Exception {
		Event event = publishedEvent(2);

		mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DUPLICATE_REGISTRATION"));
	}

	@Test
	void rejectsRegistrationWhenTheEventIsNotPublished() throws Exception {
		Event event = draftEvent(2);

		mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("REGISTRATION_CLOSED"));
	}

	@Test
	void returnsNotFoundWhenTheEventDoesNotExist() throws Exception {
		mockMvc.perform(post("/api/student/events/{eventId}/registrations", 9999)
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isNotFound());
	}

	@Test
	void requiresAStudentToken() throws Exception {
		Event event = publishedEvent(2);

		mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId()))
				.andExpect(status().isUnauthorized());
	}

	private Event publishedEvent(int capacity) {
		Event event = draftEvent(capacity);
		return eventService.publishEvent(event.getId(), event.getOrganizerId(), Instant.now());
	}

	private Event draftEvent(int capacity) {
		Instant now = Instant.now();
		return eventService.createEvent(
				1L,
				"Robotics Workshop",
				"Campus event",
				capacity,
				now.minusSeconds(3600),
				now.plusSeconds(3600),
				now.plusSeconds(7200),
				now.plusSeconds(10800),
				now.plusSeconds(3600));
	}
}
