
package com.campusevents.backend.dashboard;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.EventStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardServiceTest {

    private static final long ORGANIZER_ID = 7L;
    private static final String EMAIL = "organizer@example.test";

    private DashboardRepository repository;
    private UserRepository users;
    private MockEnvironment environment;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        repository = mock(DashboardRepository.class);
        users = mock(UserRepository.class);
        environment = new MockEnvironment();
        environment.setActiveProfiles("postgres", "b17-db");

        service = new DashboardService(
                repository,
                users,
                new CsvExportService(),
                environment
        );
    }

    private void allowOrganizer() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(
                new User(
                        ORGANIZER_ID,
                        EMAIL,
                        "fixture-hash",
                        "Organizer",
                        Role.ORGANIZER,
                        true
                )));
    }

    private EventStatisticsResponse counts(
            int capacity,
            long confirmed,
            long waiting,
            long attended,
            long noShow) {

        return EventStatisticsResponse.fromCounts(
                11L,
                "Workshop",
                EventStatus.PUBLISHED,
                capacity,
                confirmed,
                waiting,
                attended,
                noShow
        );
    }

    private void assertRejected(
            HttpStatus status,
            Runnable operation) {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                operation::run
        );

        assertEquals(status, exception.getStatusCode());
    }

    @Test
    void calculatesAllStatisticsFromRegistrationStatuses() {
        EventStatisticsResponse result =
                counts(100, 40, 15, 30, 10);

        assertEquals(100, result.capacity());
        assertEquals(40L, result.confirmedCount());
        assertEquals(80L, result.occupiedCount());
        assertEquals(20, result.remainingSeats());
        assertEquals(15L, result.waitingCount());
        assertEquals(30L, result.attendedCount());
        assertEquals(10L, result.noShowCount());
        assertEquals(40L, result.attendancePopulation());

        assertEquals(
                new BigDecimal("40.00"),
                result.occupancyRate()
        );

        assertEquals(
                new BigDecimal("75.00"),
                result.attendanceRate()
        );

        assertEquals(
                new BigDecimal("25.00"),
                result.noShowRate()
        );
    }

    @Test
    void producesZeroRatesForAnEmptyEvent() {
        EventStatisticsResponse result =
                counts(50, 0, 0, 0, 0);

        assertEquals(50, result.remainingSeats());
        assertEquals(0L, result.occupiedCount());
        assertEquals(0L, result.attendancePopulation());

        assertEquals(
                new BigDecimal("0.00"),
                result.occupancyRate()
        );

        assertEquals(
                new BigDecimal("0.00"),
                result.attendanceRate()
        );

        assertEquals(
                new BigDecimal("0.00"),
                result.noShowRate()
        );
    }

    @Test
    void doesNotTreatUnmarkedConfirmedParticipantsAsNoShows() {
        EventStatisticsResponse result =
                counts(50, 25, 8, 0, 0);

        assertEquals(25, result.remainingSeats());

        assertEquals(
                new BigDecimal("50.00"),
                result.occupancyRate()
        );

        assertEquals(0L, result.attendancePopulation());

        assertEquals(
                new BigDecimal("0.00"),
                result.attendanceRate()
        );

        assertEquals(
                new BigDecimal("0.00"),
                result.noShowRate()
        );
    }

    @Test
    void roundsPercentagesToTwoDecimalPlaces() {
        EventStatisticsResponse result =
                counts(9, 3, 0, 2, 1);

        assertEquals(
                new BigDecimal("33.33"),
                result.occupancyRate()
        );

        assertEquals(
                new BigDecimal("66.67"),
                result.attendanceRate()
        );

        assertEquals(
                new BigDecimal("33.33"),
                result.noShowRate()
        );
    }

    @Test
    void clampsRemainingSeatsWithoutHidingAnInconsistentOccupancyRate() {
        EventStatisticsResponse result =
                counts(10, 12, 0, 0, 0);

        assertEquals(0, result.remainingSeats());

        assertEquals(
                new BigDecimal("120.00"),
                result.occupancyRate()
        );
    }

    @Test
    void readsStatisticsUsingTheAuthenticatedOrganizersId() {
        allowOrganizer();

        EventStatisticsResponse result =
                counts(50, 5, 2, 1, 0);

        when(repository.findAllByOrganizerId(ORGANIZER_ID))
                .thenReturn(List.of(result));

        when(repository.findStatistics(ORGANIZER_ID, 11L))
                .thenReturn(Optional.of(result));

        assertEquals(
                List.of(result),
                service.getDashboard(EMAIL)
        );

        assertEquals(
                result,
                service.getStatistics(EMAIL, 11L)
        );

        verify(repository)
                .findAllByOrganizerId(ORGANIZER_ID);

        verify(repository)
                .findStatistics(ORGANIZER_ID, 11L);
    }

    @Test
    void rejectsStatisticsAndExportsForMissingOrUnownedEvents() {
        allowOrganizer();

        when(repository.findStatistics(ORGANIZER_ID, 99L))
                .thenReturn(Optional.empty());

        when(repository.findParticipants(ORGANIZER_ID, 99L))
                .thenReturn(Optional.empty());

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> service.getStatistics(EMAIL, 99L)
        );

        assertRejected(
                HttpStatus.NOT_FOUND,
                () -> service.exportParticipants(EMAIL, 99L)
        );
    }

    @Test
    void rejectsInactiveAndNonOrganizerAccounts() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(
                new User(
                        ORGANIZER_ID,
                        EMAIL,
                        "fixture-hash",
                        "Inactive Organizer",
                        Role.ORGANIZER,
                        false
                )));

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> service.getDashboard(EMAIL)
        );

        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(
                new User(
                        ORGANIZER_ID,
                        EMAIL,
                        "fixture-hash",
                        "Student",
                        Role.STUDENT,
                        true
                )));

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> service.exportParticipants(EMAIL, 11L)
        );

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertRejected(
                HttpStatus.FORBIDDEN,
                () -> service.getStatistics(EMAIL, 11L)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsRequestsWithoutPersistentAuthenticationProfile() {
        environment.setActiveProfiles("postgres");

        assertRejected(
                HttpStatus.SERVICE_UNAVAILABLE,
                () -> service.getDashboard(EMAIL)
        );

        verifyNoInteractions(users, repository);
    }

    @Test
    void rejectsMissingAuthenticatedIdentity() {
        assertRejected(
                HttpStatus.UNAUTHORIZED,
                () -> service.getDashboard(null)
        );

        verifyNoInteractions(users, repository);
    }

    @Test
    void exportsHeadersForAnOwnedEventWithoutParticipants() {
        allowOrganizer();

        when(repository.findParticipants(ORGANIZER_ID, 11L))
                .thenReturn(Optional.of(List.of()));

        assertArrayEquals(
                CsvExportService.HEADER.getBytes(
                        StandardCharsets.UTF_8
                ),
                service.exportParticipants(EMAIL, 11L)
        );
    }
}
