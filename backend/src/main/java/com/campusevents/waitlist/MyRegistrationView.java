package com.campusevents.waitlist;

import com.campusevents.registration.RegistrationStatus;

/**
 * What a student sees about their own registration: status and, while WAITLISTED, the current queue position
 * (1 = next to be promoted). waitlistPosition is null for any other status.
 */
public record MyRegistrationView(long registrationId, long eventId, RegistrationStatus status, Integer waitlistPosition) {
}
