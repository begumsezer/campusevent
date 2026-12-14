

package com.campusevents.backend.dashboard;

import com.campusevents.backend.auth.AuthService;
import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;
import com.campusevents.backend.event.Event;
import com.campusevents.backend.event.EventService;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"postgres", "b17-db"})
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DashboardIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(
            DynamicPropertyRegistry registry) {

        registry.add(
                "spring.datasource.url",
                POSTGRES::getJdbcUrl
        );

        registry.add(
                "spring.datasource.username",
                POSTGRES::getUsername
        );

        registry.add(
                "spring.datasource.password",
                POSTGRES::getPassword
        );
    }

    private static final String BASE =
            "/api/organizer";

    private static final String DASHBOARD =
            BASE + "/dashboard/statistics";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private AuthService authService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EventService events;

    @Autowired
    private RegistrationRepository registrations;

    @Autowired
    private JdbcTemplate jdbc;

    private User organizer;
    private User otherOrganizer;
    private User student;
    private User admin;

    private String organizerToken;
    private String otherToken;
    private String studentToken;
    private String adminToken;

    private String fixturePassword;
    private String fixturePasswordHash;

    private Event event;

    @BeforeEach
    void setUp() {

        // Each test owns unique users and events in the isolated database.

        fixturePassword =
                UUID.randomUUID().toString();

        fixturePasswordHash =
                passwordEncoder.encode(fixturePassword);

        organizer = user(
                "Dashboard Organizer",
                Role.ORGANIZER
        );

        otherOrganizer = user(
                "Other Organizer",
                Role.ORGANIZER
        );

        student = user(
                "Access Test Student",
                Role.STUDENT
        );

        admin = user(
                "Access Test Admin",
                Role.ADMIN
        );

        organizerToken = bearer(organizer);
        otherToken = bearer(otherOrganizer);
        studentToken = bearer(student);
        adminToken = bearer(admin);

        event = createEvent(
                organizer,
                "Dashboard Workshop",
                10
        );
    }

    private User user(String name, Role role) {

        return users.save(
                new User(
                        null,
                        UUID.randomUUID() + "@example.test",
                        fixturePasswordHash,
                        name,
                        role,
                        true
                )
        );
    }

    private String bearer(User user) {

        return "Bearer " + authService.login(
                user.getEmail(),
                fixturePassword
        );
    }

    private Event createEvent(
            User owner,
            String title,
            int capacity) {

        Instant now =
                Instant.now().truncatedTo(
                        ChronoUnit.SECONDS
                );

        Event created = events.createEvent(
                owner.getId(),
                title,
                "B26 test event",
                capacity,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.plusSeconds(3600)
        );

        return events.publishEvent(
                created.getId(),
                owner.getId(),
                now
        );
    }

    private Registration register(
            Event target,
            String name,
            RegistrationStatus status) {

        User participant =
                user(name, Role.STUDENT);

        return registrations.save(
                Registration.newRegistration(
                        target.getId(),
                        participant.getId(),
                        status,
                        Instant.now().truncatedTo(
                                ChronoUnit.SECONDS
                        )
                )
        );
    }

    private String statisticsUrl(long eventId) {

        return BASE + "/events/"
                + eventId
                + "/statistics";
    }

    private String exportUrl(long eventId) {

        return BASE + "/events/"
                + eventId
                + "/participants/export";
    }

    @Test
    void retrievesAccurateStatisticsAndReflectsCommittedRegistrationChanges()
            throws Exception {

        Registration confirmed = register(
                event,
                "Confirmed One",
                RegistrationStatus.CONFIRMED
        );

        register(
                event,
                "Confirmed Two",
                RegistrationStatus.CONFIRMED
        );

        register(
                event,
                "Attended One",
                RegistrationStatus.ATTENDED
        );

        register(
                event,
                "No-show One",
                RegistrationStatus.NO_SHOW
        );

        register(
                event,
                "Waiting One",
                RegistrationStatus.WAITLISTED
        );

        register(
                event,
                "Cancelled One",
                RegistrationStatus.CANCELLED
        );

        mvc.perform(
                        get(statisticsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.eventId")
                                .value(event.getId())
                )
                .andExpect(
                        jsonPath("$.capacity").value(10)
                )
                .andExpect(
                        jsonPath("$.confirmedCount").value(2)
                )
                .andExpect(
                        jsonPath("$.occupiedCount").value(4)
                )
                .andExpect(
                        jsonPath("$.remainingSeats").value(6)
                )
                .andExpect(
                        jsonPath("$.waitingCount").value(1)
                )
                .andExpect(
                        jsonPath("$.attendedCount").value(1)
                )
                .andExpect(
                        jsonPath("$.noShowCount").value(1)
                )
                .andExpect(
                        jsonPath("$.attendancePopulation").value(2)
                )
                .andExpect(
                        jsonPath("$.occupancyRate").value(20.0)
                )
                .andExpect(
                        jsonPath("$.attendanceRate").value(50.0)
                )
                .andExpect(
                        jsonPath("$.noShowRate").value(50.0)
                );

        registrations.save(
                confirmed.withStatus(
                        RegistrationStatus.ATTENDED
                )
        );

        assertEquals(
                "ATTENDED",
                jdbc.queryForObject(
                        "SELECT status FROM registrations WHERE id = ?",
                        String.class,
                        confirmed.id()
                )
        );

        mvc.perform(
                        get(statisticsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.confirmedCount").value(1)
                )
                .andExpect(
                        jsonPath("$.occupiedCount").value(4)
                )
                .andExpect(
                        jsonPath("$.remainingSeats").value(6)
                )
                .andExpect(
                        jsonPath("$.attendedCount").value(2)
                )
                .andExpect(
                        jsonPath("$.attendancePopulation").value(3)
                )
                .andExpect(
                        jsonPath("$.occupancyRate").value(10.0)
                )
                .andExpect(
                        jsonPath("$.attendanceRate").value(66.67)
                )
                .andExpect(
                        jsonPath("$.noShowRate").value(33.33)
                );
    }

    @Test
    void listsOnlyOwnedEventsAndIncludesEventsWithoutRegistrations()
            throws Exception {

        Event emptyEvent = createEvent(
                organizer,
                "Empty Workshop",
                25
        );

        createEvent(
                otherOrganizer,
                "Private Workshop",
                50
        );

        mvc.perform(
                        get(DASHBOARD)
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.length()").value(2)
                )
                .andExpect(
                        jsonPath("$[0].eventId")
                                .value(event.getId())
                )
                .andExpect(
                        jsonPath("$[1].eventId")
                                .value(emptyEvent.getId())
                )
                .andExpect(
                        jsonPath("$[1].confirmedCount").value(0)
                )
                .andExpect(
                        jsonPath("$[1].waitingCount").value(0)
                )
                .andExpect(
                        jsonPath("$[1].attendedCount").value(0)
                )
                .andExpect(
                        jsonPath("$[1].noShowCount").value(0)
                )
                .andExpect(
                        jsonPath("$[1].remainingSeats").value(25)
                )
                .andExpect(
                        jsonPath("$[1].occupancyRate").value(0.0)
                )
                .andExpect(
                        jsonPath("$[1].attendanceRate").value(0.0)
                )
                .andExpect(
                        jsonPath("$[1].noShowRate").value(0.0)
                );

        mvc.perform(
                        get(DASHBOARD)
                                .header(
                                        "Authorization",
                                        otherToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.length()").value(1)
                )
                .andExpect(
                        jsonPath("$[0].title")
                                .value("Private Workshop")
                );
    }

    @Test
    void exportsCurrentUtf8ParticipantRowsWithoutUnrelatedOrSensitiveData()
            throws Exception {

        Registration confirmed = register(
                event,
                "Ayşe, \"Çelik\"",
                RegistrationStatus.CONFIRMED
        );

        register(
                event,
                "=1+1",
                RegistrationStatus.NO_SHOW
        );

        register(
                event,
                "Deniz Kaya",
                RegistrationStatus.CONFIRMED
        );

        register(
                event,
                "Excluded Waiting",
                RegistrationStatus.WAITLISTED
        );

        register(
                event,
                "Excluded Cancelled",
                RegistrationStatus.CANCELLED
        );

        register(
                createEvent(
                        otherOrganizer,
                        "Other Event",
                        10
                ),
                "Other Private Participant",
                RegistrationStatus.CONFIRMED
        );

        registrations.save(
                confirmed.withStatus(
                        RegistrationStatus.ATTENDED
                )
        );

        byte[] bytes = mvc.perform(
                        get(exportUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        content().contentType(
                                "text/csv;charset=UTF-8"
                        )
                )
                .andExpect(
                        header().string(
                                "Content-Disposition",
                                "attachment; filename=\"event-"
                                        + event.getId()
                                        + "-participants.csv\""
                        )
                )
                .andExpect(
                        header().string(
                                "Cache-Control",
                                containsString("no-store")
                        )
                )
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        String csv = new String(
                bytes,
                StandardCharsets.UTF_8
        );

        assertTrue(
                csv.startsWith(CsvExportService.HEADER)
        );

        assertTrue(
                csv.contains(
                        "\"Ayşe, \"\"Çelik\"\"\",\"ATTENDED\""
                )
        );

        assertTrue(
                csv.contains(
                        "\"'=1+1\",\"NO_SHOW\""
                )
        );

        assertTrue(
                csv.contains(
                        "\"Deniz Kaya\",\"CONFIRMED\""
                )
        );

        assertEquals(
                4L,
                csv.lines().count()
        );

        assertFalse(
                csv.contains("Excluded Waiting")
        );

        assertFalse(
                csv.contains("Excluded Cancelled")
        );

        assertFalse(
                csv.contains("Other Private Participant")
        );

        assertFalse(
                csv.contains(fixturePasswordHash)
        );

        assertFalse(
                csv.contains(fixturePassword)
        );

        assertFalse(
                csv.contains(organizer.getEmail())
        );

        assertFalse(
                csv.contains("@example.test")
        );
    }

    @Test
    void exportsAValidHeaderOnlyCsvForAnOwnedEventWithoutEligibleParticipants()
            throws Exception {

        mvc.perform(
                        get(exportUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        content().bytes(
                                CsvExportService.HEADER.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        )
                );

        register(
                event,
                "Waiting Only",
                RegistrationStatus.WAITLISTED
        );

        register(
                event,
                "Cancelled Only",
                RegistrationStatus.CANCELLED
        );

        mvc.perform(
                        get(exportUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        content().bytes(
                                CsvExportService.HEADER.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        )
                );
    }

    @Test
    void preventsAnOrganizerFromAccessingAnotherOrganizersStatisticsOrCsv()
            throws Exception {

        register(
                event,
                "Private Participant",
                RegistrationStatus.CONFIRMED
        );

        mvc.perform(
                        get(statisticsUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        otherToken
                                )
                )
                .andExpect(status().isNotFound());

        mvc.perform(
                        get(exportUrl(event.getId()))
                                .header(
                                        "Authorization",
                                        otherToken
                                )
                )
                .andExpect(status().isNotFound());

        mvc.perform(
                        get(statisticsUrl(Long.MAX_VALUE))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isNotFound());

        mvc.perform(
                        get(exportUrl(Long.MAX_VALUE))
                                .header(
                                        "Authorization",
                                        organizerToken
                                )
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void requiresAuthenticationAndOrganizerRoleForAllDashboardEndpoints()
            throws Exception {

        for (String url : new String[]{
                DASHBOARD,
                statisticsUrl(event.getId()),
                exportUrl(event.getId())
        }) {

            mvc.perform(get(url))
                    .andExpect(
                            status().isUnauthorized()
                    );

            mvc.perform(
                            get(url)
                                    .header(
                                            "Authorization",
                                            studentToken
                                    )
                    )
                    .andExpect(
                            status().isForbidden()
                    );

            mvc.perform(
                            get(url)
                                    .header(
                                            "Authorization",
                                            adminToken
                                    )
                    )
                    .andExpect(
                            status().isForbidden()
                    );
        }
    }

    @Test
    void rejectsPreviouslyIssuedTokensAfterOrganizerDeactivationOrRoleChange()
            throws Exception {

        jdbc.update(
                "UPDATE users SET active = FALSE WHERE id = ?",
                organizer.getId()
        );

        for (String url : new String[]{
                DASHBOARD,
                statisticsUrl(event.getId()),
                exportUrl(event.getId())
        }) {

            mvc.perform(
                            get(url)
                                    .header(
                                            "Authorization",
                                            organizerToken
                                    )
                    )
                    .andExpect(
                            status().isForbidden()
                    );
        }

        jdbc.update(
                "UPDATE users SET active = TRUE, role = 'STUDENT' WHERE id = ?",
                organizer.getId()
        );

        for (String url : new String[]{
                DASHBOARD,
                statisticsUrl(event.getId()),
                exportUrl(event.getId())
        }) {

            mvc.perform(
                            get(url)
                                    .header(
                                            "Authorization",
                                            organizerToken
                                    )
                    )
                    .andExpect(
                            status().isForbidden()
                    );
        }
    }
}
