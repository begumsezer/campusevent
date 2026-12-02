package com.campusevents.waitlist;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.RegistrationNotFoundException;

/** Maps waiting-list errors to the HTTP codes in FS-1: 409 DUPLICATE_REGISTRATION, 422 WAITLIST_FULL. */
@RestControllerAdvice
public class WaitlistExceptionHandler {

    @ExceptionHandler(WaitlistFullException.class)
    ResponseEntity<Map<String, String>> waitlistFull(WaitlistFullException e) {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, WaitlistFullException.CODE, e);
    }

    @ExceptionHandler(EventNotFullException.class)
    ResponseEntity<Map<String, String>> eventNotFull(EventNotFullException e) {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, EventNotFullException.CODE, e);
    }

    @ExceptionHandler(DuplicateRegistrationException.class)
    ResponseEntity<Map<String, String>> duplicate(DuplicateRegistrationException e) {
        return error(HttpStatus.CONFLICT, DuplicateRegistrationException.CODE, e);
    }

    @ExceptionHandler(RegistrationNotFoundException.class)
    ResponseEntity<Map<String, String>> notFound(RegistrationNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, RegistrationNotFoundException.CODE, e);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String code, RuntimeException e) {
        return ResponseEntity.status(status).body(Map.of("code", code, "message", e.getMessage()));
    }
}
