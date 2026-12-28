package com.campusevents.backend.registration;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RegistrationExceptionHandler {

        @ExceptionHandler(RegistrationClosedException.class)
        ResponseEntity<Map<String, String>> registrationClosed(RegistrationClosedException closed) {
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                                .body(Map.of("code", closed.code(), "message", "Registration is closed."));
        }

        @ExceptionHandler(OverlappingEventRegistrationException.class)
        ResponseEntity<Map<String, String>> overlappingEvent(OverlappingEventRegistrationException overlap) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(Map.of("code", overlap.code(), "message",
                                                "You already have an active registration for an event at the same time."));
        }

        @ExceptionHandler(CancellationDeadlinePassedException.class)
        ResponseEntity<Map<String, String>> cancellationDeadlinePassed(CancellationDeadlinePassedException passed) {
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                                .body(Map.of("code", passed.code(), "message", passed.getReason()));
        }
}