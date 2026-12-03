package com.campusevents.backend.registration;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

@RestController
@RequestMapping("/api/student/events/{eventId}/registrations")
@PreAuthorize("hasRole('STUDENT')")
public class RegistrationController {

	private final RegistrationService registrationService;
	private final UserRepository userRepository;

	public RegistrationController(RegistrationService registrationService, UserRepository userRepository) {
		this.registrationService = registrationService;
		this.userRepository = userRepository;
	}

	@PostMapping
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
