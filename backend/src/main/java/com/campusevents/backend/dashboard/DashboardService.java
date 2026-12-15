
package com.campusevents.backend.dashboard;

import com.campusevents.backend.auth.Role;
import com.campusevents.backend.auth.User;
import com.campusevents.backend.auth.UserRepository;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final UserRepository userRepository;
    private final CsvExportService csvExportService;
    private final Environment environment;

    public DashboardService(
            DashboardRepository dashboardRepository,
            UserRepository userRepository,
            CsvExportService csvExportService,
            Environment environment) {
        this.dashboardRepository = dashboardRepository;
        this.userRepository = userRepository;
        this.csvExportService = csvExportService;
        this.environment = environment;
    }

    public List<EventStatisticsResponse> getDashboard(String email) {
        long organizerId = requireOrganizer(email);
        return dashboardRepository.findAllByOrganizerId(organizerId);
    }

    public EventStatisticsResponse getStatistics(String email, long eventId) {
        long organizerId = requireOrganizer(email);
        return dashboardRepository.findStatistics(organizerId, eventId)
                .orElseThrow(this::eventNotFound);
    }

    public byte[] exportParticipants(String email, long eventId) {
        long organizerId = requireOrganizer(email);
        List<ParticipantExportRow> rows = dashboardRepository
                .findParticipants(organizerId, eventId)
                .orElseThrow(this::eventNotFound);
        return csvExportService.export(rows);
    }

    private long requireOrganizer(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentication is required.");
        }

        // In the current application, JdbcUserRepository is enabled by b17-db.
        // Never map an in-memory account ID to a persistent event owner ID.
        if (!environment.matchesProfiles("b17-db")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Dashboard requires persistent user authentication.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(this::organizerAccessDenied);

        if (user.getId() == null || !user.isActive() || user.getRole() != Role.ORGANIZER) {
            throw organizerAccessDenied();
        }

        return user.getId();
    }

    private ResponseStatusException organizerAccessDenied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN,
                "An active organizer account is required.");
    }

    private ResponseStatusException eventNotFound() {
        // A missing event and an event owned by someone else are indistinguishable.
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Event not found.");
    }
}
