package com.campusevents.backend.registration;

public class DuplicateRegistrationException extends RuntimeException {

	public String code() {
		return "DUPLICATE_REGISTRATION";
	}

	public int httpStatus() {
		return 409;
	}
}
