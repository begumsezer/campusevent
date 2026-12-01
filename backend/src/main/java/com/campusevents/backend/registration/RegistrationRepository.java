package com.campusevents.backend.registration;

public interface RegistrationRepository {

	long nextId();

	void save(Long studentId, Long eventId, Registration registration);

	int countByStudentIdAndEventId(Long studentId, Long eventId);

	int countByEventId(Long eventId);
}
