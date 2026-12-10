package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

import com.campusevents.backend.event.Event;
import com.campusevents.registration.RegistrationStatus;

/**
 * NFR-1: capacity 50 and a waitlist large enough for the other 150 students.
 * The production waitlist stays at 50% of capacity; this test raises only its own configuration to 300%.
 */
@SpringBootTest
@ActiveProfiles("postgres")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestPropertySource(properties = "campusevents.waitlist.percent-of-capacity=300")
class RegistrationConcurrencyTest extends PostgresRegistrationTestSupport {

    private static final int CAPACITY = 50;
    private static final int STUDENTS = 200;

    @DynamicPropertySource
    static void pool(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "40");
        registry.add("spring.datasource.hikari.connection-timeout", () -> "120000");
    }

    @Autowired
    private RegistrationService registrationService;

    private long organizerId;
    private final List<Long> studentIds = new ArrayList<>();

    @BeforeAll
    void createAccounts() {
        deleteAll();
        organizerId = insertUser("concurrency-organizer@example.test", "ORGANIZER", "Concurrency Organizer");
        for (int i = 0; i < STUDENTS; i++) {
            studentIds.add(insertUser("concurrency-" + i + "@example.test", "STUDENT", "Student " + i));
        }
    }

    @BeforeEach
    void emptyRegistrations() {
        jdbc.update("DELETE FROM registrations");
        jdbc.update("DELETE FROM events");
    }

    @RepeatedTest(20)
    void twoHundredStudentsProduceFiftyConfirmedAndOneHundredFiftyWaitlisted(RepetitionInfo repetition) throws Exception {
        Event event = publishOpenEvent(organizerId, "Concurrency " + repetition.getCurrentRepetition(), CAPACITY);
        CyclicBarrier start = new CyclicBarrier(STUDENTS);
        ExecutorService pool = Executors.newFixedThreadPool(STUDENTS);
        try {
            List<Callable<RegistrationStatus>> attempts = studentIds.stream()
                    .map(studentId -> (Callable<RegistrationStatus>) () -> {
                        start.await(60, TimeUnit.SECONDS);
                        return registrationService.register(event.getId(), studentId).registration().status();
                    })
                    .toList();
            List<Future<RegistrationStatus>> futures = pool.invokeAll(attempts, 120, TimeUnit.SECONDS);
            List<Throwable> failures = new ArrayList<>();
            long confirmed = 0;
            long waitlisted = 0;
            for (Future<RegistrationStatus> future : futures) {
                if (future.isCancelled() || !future.isDone()) {
                    failures.add(new IllegalStateException("registration did not finish"));
                    continue;
                }
                try {
                    RegistrationStatus status = future.get();
                    if (status == RegistrationStatus.CONFIRMED) {
                        confirmed++;
                    } else if (status == RegistrationStatus.WAITLISTED) {
                        waitlisted++;
                    } else {
                        failures.add(new IllegalStateException("unexpected status " + status));
                    }
                } catch (Exception failure) {
                    failures.add(failure);
                }
            }

            assertThat(failures)
                    .as("run %s", repetition.getCurrentRepetition())
                    .isEmpty();
            assertThat(confirmed)
                    .as("run %s confirmed", repetition.getCurrentRepetition())
                    .isEqualTo(CAPACITY);
            assertThat(waitlisted)
                    .as("run %s waitlisted", repetition.getCurrentRepetition())
                    .isEqualTo(STUDENTS - CAPACITY);
            assertThat(countByStatus(event.getId(), "CONFIRMED"))
                    .as("run %s stored confirmed", repetition.getCurrentRepetition())
                    .isEqualTo(CAPACITY);
            assertThat(countByStatus(event.getId(), "WAITLISTED"))
                    .as("run %s stored waitlisted", repetition.getCurrentRepetition())
                    .isEqualTo(STUDENTS - CAPACITY);
            Long distinctStudents = jdbc.queryForObject(
                    "SELECT count(DISTINCT student_id) FROM registrations WHERE event_id = ?",
                    Long.class, event.getId());
            assertThat(distinctStudents)
                    .as("run %s distinct students", repetition.getCurrentRepetition())
                    .isEqualTo((long) STUDENTS);
        } finally {
            pool.shutdownNow();
        }
    }
}
