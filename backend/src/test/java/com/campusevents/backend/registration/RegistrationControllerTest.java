package com.campusevents.backend.registration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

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

	@Autowired
	private RegistrationRepository registrations;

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

	@Test
	void listsOnlyTheAuthenticatedStudentsRegistrationsWithCurrentQueuePosition() throws Exception {
		var studentId = userRepository.findByEmail(STUDENT_EMAIL).orElseThrow().getId();
		var nextStudentId = studentId + 1;
		var confirmed = publishedEvent(2);
		var waitlisted = publishedEvent(2);
		var cancelled = publishedEvent(2);
		var now = Instant.now();

		registrations.save(Registration.newRegistration(confirmed.getId(), studentId, RegistrationStatus.CONFIRMED, now));
		registrations.save(Registration.newRegistration(waitlisted.getId(), nextStudentId, RegistrationStatus.WAITLISTED, now.minusSeconds(1)));
		registrations.save(Registration.newRegistration(waitlisted.getId(), studentId, RegistrationStatus.WAITLISTED, now.plusSeconds(1)));
		registrations.save(Registration.newRegistration(cancelled.getId(), studentId, RegistrationStatus.CANCELLED, now.plusSeconds(2)));

		mockMvc.perform(get("/api/student/registrations")
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].status").value("CANCELLED"))
				.andExpect(jsonPath("$[1].status").value("WAITLISTED"))
				.andExpect(jsonPath("$[1].waitlistPosition").value(2))
				.andExpect(jsonPath("$[2].status").value("CONFIRMED"));
	}

	@Test
	void requiresAuthenticationToListRegistrations() throws Exception {
		mockMvc.perform(get("/api/student/registrations")).andExpect(status().isUnauthorized());
	}

	@Test
	void withdrawsOnlyAnOwnedWaitlistRegistrationAndKeepsHistory() throws Exception {
		long studentId = userRepository.findByEmail(STUDENT_EMAIL).orElseThrow().getId();
		Event event = publishedEvent(2);
		var own = registrations.save(Registration.newRegistration(
				event.getId(), studentId, RegistrationStatus.WAITLISTED, Instant.now()));
		var other = registrations.save(Registration.newRegistration(
				event.getId(), studentId + 1, RegistrationStatus.WAITLISTED, Instant.now()));
		var confirmed = registrations.save(Registration.newRegistration(
				event.getId(), studentId, RegistrationStatus.CONFIRMED, Instant.now()));

		mockMvc.perform(delete("/api/student/registrations/{id}/waitlist", other.id())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/student/registrations/{id}/waitlist", confirmed.id())
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isUnprocessableContent());
		for (int attempt = 0; attempt < 2; attempt++) {
			mockMvc.perform(delete("/api/student/registrations/{id}/waitlist", own.id())
							.header("Authorization", "Bearer " + studentToken))
					.andExpect(status().isNoContent());
		}
		mockMvc.perform(get("/api/student/registrations")
						.header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + own.id() + ")].status").value("CANCELLED"))
				.andExpect(jsonPath("$[?(@.id == " + own.id() + ")].canWithdraw").value(false));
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
