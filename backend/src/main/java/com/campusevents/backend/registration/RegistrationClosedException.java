package com.campusevents.backend.registration;

public class RegistrationClosedException extends RuntimeException {

	public String code() {
		return "REGISTRATION_CLOSED";
	}

	public int httpStatus() {
		return 422;
	}
}
