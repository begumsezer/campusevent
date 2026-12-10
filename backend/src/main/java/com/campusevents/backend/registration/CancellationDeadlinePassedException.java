package com.campusevents.backend.registration;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CancellationDeadlinePassedException extends ResponseStatusException {

        public static final String CODE = "CANCELLATION_DEADLINE_PASSED";

        public CancellationDeadlinePassedException() {
                super(HttpStatus.UNPROCESSABLE_CONTENT, "Cancellation deadline has passed.");
        }

        public String code() {
                return CODE;
        }
}