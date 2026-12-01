package com.campusevents.backend.registration;

import java.util.UUID;

public interface RegistrationRepository {

	void save(UUID studentId, UUID eventId, Registration registration);

	int countByStudentIdAndEventId(UUID studentId, UUID eventId);

	int countByEventId(UUID eventId);
}
