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

import com.campusevents.backend.auth.StudentIdentity;
import com.campusevents.registration.RegistrationStatus;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class RegistrationController {

	private final RegistrationService registrationService;
	private final StudentIdentity students;

	private final StudentRegistrationQuery studentRegistrations;

	public RegistrationController(RegistrationService registrationService, StudentIdentity students,
	        StudentRegistrationQuery studentRegistrations) {
	    this.studentRegistrations = studentRegistrations;
		this.registrationService = registrationService;
		this.students = students;
	}

	@GetMapping("/registrations")
	public List<StudentRegistrationView> registrations(Authentication authentication) {
		return studentRegistrations.findByStudentId(students.requireId(authentication));
	}

	@DeleteMapping("/registrations/{registrationId}/waitlist")
	public ResponseEntity<Void> withdraw(@PathVariable long registrationId, Authentication authentication) {
		registrationService.cancel(registrationId, students.requireId(authentication), RegistrationStatus.WAITLISTED);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/registrations/{registrationId}")
	public ResponseEntity<Void> cancel(@PathVariable long registrationId, Authentication authentication) {
		registrationService.cancel(registrationId, students.requireId(authentication), RegistrationStatus.CONFIRMED);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/events/{eventId}/registrations")
	public ResponseEntity<RegistrationResponse> register(@PathVariable Long eventId, Authentication authentication) {
		long studentId = students.requireId(authentication);
		try {
			RegistrationResult result = registrationService.register(eventId, studentId);
			return ResponseEntity.status(HttpStatus.CREATED).body(RegistrationResponse.from(result));
		} catch (IllegalArgumentException notFound) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFound.getMessage());
		}
	}

}
