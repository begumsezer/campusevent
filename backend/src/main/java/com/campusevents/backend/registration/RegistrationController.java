package com.campusevents.backend.registration;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.registration.RegistrationStatus;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class RegistrationController {

	private final RegistrationService registrationService;
	private final UserRepository userRepository;

	private final StudentRegistrationQuery studentRegistrations;

	public RegistrationController(RegistrationService registrationService, UserRepository userRepository,
	        StudentRegistrationQuery studentRegistrations) {
	    this.studentRegistrations = studentRegistrations;
		this.registrationService = registrationService;
		this.userRepository = userRepository;
	}

	@GetMapping("/registrations")
	public List<StudentRegistrationView> registrations(Authentication authentication) {
		return studentRegistrations.findByStudentId(currentStudent(authentication).getId());
	}

	@DeleteMapping("/registrations/{registrationId}/waitlist")
	public ResponseEntity<Void> withdraw(@PathVariable long registrationId, Authentication authentication) {
		registrationService.cancel(registrationId, currentStudent(authentication).getId(), RegistrationStatus.WAITLISTED);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/registrations/{registrationId}")
	public ResponseEntity<Void> cancel(@PathVariable long registrationId, Authentication authentication) {
		registrationService.cancel(registrationId, currentStudent(authentication).getId(), RegistrationStatus.CONFIRMED);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/events/{eventId}/registrations")
	public ResponseEntity<RegistrationResponse> register(@PathVariable Long eventId, Authentication authentication) {
		User student = currentStudent(authentication);
		try {
			RegistrationResult result = registrationService.register(eventId, student.getId());
			return ResponseEntity.status(HttpStatus.CREATED).body(RegistrationResponse.from(result));
		} catch (IllegalArgumentException notFound) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFound.getMessage());
		}
	}

	private User currentStudent(Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
		}
		User student = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Student account not found."));
		if (!student.isActive() || student.getRole() != Role.STUDENT) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
		}
		return student;
	}
}
