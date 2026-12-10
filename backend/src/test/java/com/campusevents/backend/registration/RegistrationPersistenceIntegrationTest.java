package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.registration.DuplicateRegistrationException;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistFullException;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres")
class RegistrationPersistenceIntegrationTest extends PostgresRegistrationTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private long organizerId;

    @BeforeEach
    void cleanDatabase() {
        deleteAll();
        organizerId = insertUser("organizer@example.test", "ORGANIZER", "Test Organizer");
    }

    @Test
    void persistsAConfirmedRegistrationAndUpdatesRemainingSeats() throws Exception {
        Event event = publishOpenEvent(organizerId, "Seat Check", 2);
        User student = mirror("student@example.test", Role.STUDENT, "Test Student");

        mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
                        .header("Authorization", "Bearer " + token(student)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.remainingSeats").value(1));

        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(1);
        mockMvc.perform(get("/api/student/events")
                        .header("Authorization", "Bearer " + token(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Seat Check"))
                .andExpect(jsonPath("$[0].registeredCount").value(1))
                .andExpect(jsonPath("$[0].remainingSeats").value(1));
    }

    @Test
    void rejectsADuplicateAndKeepsTheStoredRegistration() throws Exception {
        Event event = publishOpenEvent(organizerId, "Duplicate Check", 2);
        User student = mirror("duplicate@example.test", Role.STUDENT, "Duplicate Student");
        String studentToken = token(student);

        mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_REGISTRATION"));

        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(1);
    }

    @Test
    void rejectsRegistrationOutsideTheWindowWithoutInsertingARow() {
        Event event = publishOpenEvent(organizerId, "Closed Window", 2);
        closeRegistrationWindow(event.getId());
        long studentId = insertUser("STUDENT", "Late Student");

        assertThatThrownBy(() -> registrationService.register(event.getId(), studentId))
                .isInstanceOf(RegistrationClosedException.class);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isZero();
    }

    @Test
    void rejectsRegistrationBeforeTheWindowOpens() {
        Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        Event event = eventService.createEvent(
                organizerId,
                "Not Open Yet",
                "Opens later",
                2,
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.plusSeconds(14400),
                now.plusSeconds(9000));
        eventService.publishEvent(event.getId(), organizerId, now);
        long studentId = insertUser("STUDENT", "Early Student");

        assertThatThrownBy(() -> registrationService.register(event.getId(), studentId))
                .isInstanceOf(RegistrationClosedException.class);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isZero();
    }

    @Test
    void fillsCapacityThenWaitsAndRejectsPastTheWaitlistLimit() {
        Event event = publishOpenEvent(organizerId, "Capacity Boundary", 2);

        RegistrationResult first = registrationService.register(event.getId(), insertUser("STUDENT", "Seat One"));
        RegistrationResult second = registrationService.register(event.getId(), insertUser("STUDENT", "Seat Two"));
        RegistrationResult third = registrationService.register(event.getId(), insertUser("STUDENT", "Waiting"));

        assertThat(first.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(first.remainingSeats()).isEqualTo(1);
        assertThat(second.remainingSeats()).isZero();
        assertThat(third.registration().status()).isEqualTo(RegistrationStatus.WAITLISTED);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(2);
        assertThat(countByStatus(event.getId(), "WAITLISTED")).isEqualTo(1);

        assertThatThrownBy(() -> registrationService.register(event.getId(), insertUser("STUDENT", "Too Late")))
                .isInstanceOf(WaitlistFullException.class);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(2);
        assertThat(countByStatus(event.getId(), "WAITLISTED")).isEqualTo(1);
    }

    @Test
    void allowsANewRegistrationAfterThePreviousOneWasCancelled() {
        Event event = publishOpenEvent(organizerId, "Cancelled Seat", 1);
        long studentId = insertUser("STUDENT", "Returning Student");
        Registration cancelled = registrationRepository.save(Registration.newRegistration(
                event.getId(), studentId, RegistrationStatus.CANCELLED, Instant.now()));

        RegistrationResult result = registrationService.register(event.getId(), studentId);

        assertThat(cancelled.status()).isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(result.registration().status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(1);
        assertThat(countByStatus(event.getId(), "CANCELLED")).isEqualTo(1);
    }

    @Test
    void partialUniqueIndexRejectsASecondActiveRegistration() {
        Event event = publishOpenEvent(organizerId, "Unique Index", 2);
        long studentId = insertUser("STUDENT", "Indexed Student");
        registrationRepository.save(Registration.newRegistration(
                event.getId(), studentId, RegistrationStatus.CONFIRMED, Instant.now()));

        assertThatThrownBy(() -> registrationRepository.save(Registration.newRegistration(
                event.getId(), studentId, RegistrationStatus.WAITLISTED, Instant.now())))
                .isInstanceOf(DuplicateRegistrationException.class);
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(1);
        assertThat(countByStatus(event.getId(), "WAITLISTED")).isZero();
    }

    @Test
    void rolledBackRegistrationLeavesStoredRowsUnchanged() {
        Event event = publishOpenEvent(organizerId, "Rollback", 2);
        long studentId = insertUser("STUDENT", "Rollback Student");
        registrationService.register(event.getId(), studentId);

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> transactionTemplate.execute(status -> {
            registrationRepository.save(Registration.newRegistration(
                    event.getId(), insertUser("STUDENT", "Rolled Back"), RegistrationStatus.CONFIRMED, Instant.now()));
            throw new IllegalStateException("force rollback");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(1);
    }

    @Test
    void lastSeatCannotBeConfirmedTwice() throws Exception {
        Event event = publishOpenEvent(organizerId, "Last Seat", 2);
        registrationService.register(event.getId(), insertUser("STUDENT", "Already Seated"));
        long firstStudent = insertUser("STUDENT", "First");
        long secondStudent = insertUser("STUDENT", "Second");
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<RegistrationStatus> first = pool.submit(() -> registerAfter(start, event.getId(), firstStudent));
            Future<RegistrationStatus> second = pool.submit(() -> registerAfter(start, event.getId(), secondStudent));

            assertThat(java.util.List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITLISTED);
        } finally {
            pool.shutdownNow();
        }
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isEqualTo(2);
        assertThat(countByStatus(event.getId(), "WAITLISTED")).isEqualTo(1);
    }

    @Test
    void registrationEndpointRequiresAStudent() throws Exception {
        Event event = publishOpenEvent(organizerId, "Auth Check", 2);
        User organizer = mirror("auth-organizer@example.test", Role.ORGANIZER, "Auth Organizer");

        mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/student/events/{eventId}/registrations", event.getId())
                        .header("Authorization", "Bearer " + token(organizer)))
                .andExpect(status().isForbidden());
        assertThat(countByStatus(event.getId(), "CONFIRMED")).isZero();
    }

    private RegistrationStatus registerAfter(CyclicBarrier start, long eventId, long studentId) throws Exception {
        start.await(10, TimeUnit.SECONDS);
        return registrationService.register(eventId, studentId).registration().status();
    }

    private User mirror(String email, Role role, String fullName) {
        long id = insertUser(email, role.name(), fullName);
        return userRepository.save(new User(id, email, "hash", fullName, role, true));
    }

    private String token(User user) {
        return jwtService.generateToken(user.getEmail(), user.getRole());
    }
}
