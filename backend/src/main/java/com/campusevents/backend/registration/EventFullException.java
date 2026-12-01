package com.campusevents.backend.registration;

public class EventFullException extends RuntimeException {

	public String code() {
		return "EVENT_FULL";
	}

	public int httpStatus() {
		return 409;
	}
}
