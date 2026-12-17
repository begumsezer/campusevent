package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.campusevents.backend.event.ReservedCapacityRequest;
import com.campusevents.registration.RegistrationStatus;

@SpringBootTest
@ActiveProfiles("postgres")
class ReservedCapacityPersistenceIntegrationTest extends PostgresRegistrationTestSupport {

    @Autowired
    private RegistrationService registrationService;

    @BeforeEach
    void cleanDatabase() {
        deleteAll();
    }

    @Test
    void reservedSeatIsEnforcedInPostgreSQLWithoutExceedingCapacity() {
        long organizerId = insertUser("ORGANIZER", "Organizer");
        long firstGeneralStudent = insertStudent("MATH");
        long blockedStudent = insertStudent("MATH");
        long eligibleStudent = insertStudent("CS_CLUB");
        var event = publishOpenEvent(organizerId, "Reserved capacity check", 2);
        Instant releaseAt = Instant.now().plusSeconds(3600).truncatedTo(ChronoUnit.SECONDS);
        eventService.configureReservedCapacity(
                event.getId(), organizerId, new ReservedCapacityRequest("CS_CLUB", 1, null, releaseAt));

        assertThat(registrationService.register(event.getId(), firstGeneralStudent).registration().status())
                .isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(registrationService.register(event.getId(), blockedStudent).registration().status())
                .isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(registrationService.register(event.getId(), eligibleStudent).registration().status())
                .isEqualTo(RegistrationStatus.CONFIRMED);

        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(2);
        assertThat(countByStatus(event.getId(), "WAITLISTED")).isEqualTo(1);
    }

    private long insertStudent(String group) {
        long studentId = insertUser("STUDENT", group + " student");
        jdbc.update("UPDATE users SET student_group = ? WHERE id = ?", group, studentId);
        return studentId;
    }
}
