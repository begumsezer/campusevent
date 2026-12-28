package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.campusevents.registration.RegistrationStatus;

/** CR-2 / BR-10 through the real EventService lookup, which OverlappingEventTest replaces with a stub. */
@SpringBootTest
@ActiveProfiles("postgres")
class OverlappingEventPersistenceIntegrationTest extends PostgresRegistrationTestSupport {

    @Autowired
    private RegistrationService registrationService;

    @BeforeEach
    void cleanDatabase() {
        deleteAll();
    }

    @Test
    void rejectsASecondEventInTheSameTimeSlot() {
        long organizerId = insertUser("ORGANIZER", "Organizer");
        long studentId = insertUser("STUDENT", "Student");
        var first = publishOpenEvent(organizerId, "First event", 5);
        var second = publishOpenEvent(organizerId, "Second event", 5);

        assertThat(registrationService.register(first.getId(), studentId).registration().status())
                .isEqualTo(RegistrationStatus.CONFIRMED);

        assertThatThrownBy(() -> registrationService.register(second.getId(), studentId))
                .isInstanceOf(OverlappingEventRegistrationException.class);
        assertThat(countByStatus(second.getId(), "CONFIRMED")).isZero();
    }
}
