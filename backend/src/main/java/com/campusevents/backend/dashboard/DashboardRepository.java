
package com.campusevents.backend.dashboard;

import com.campusevents.backend.event.EventStatus;
import com.campusevents.registration.RegistrationStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class DashboardRepository {

    private static final String STATISTICS_SQL = """
            SELECT e.id AS event_id,
                   e.title,
                   e.status AS event_status,
                   e.capacity,
                   COUNT(r.id) FILTER (WHERE r.status = 'CONFIRMED') AS confirmed_count,
                   COUNT(r.id) FILTER (WHERE r.status = 'WAITLISTED') AS waiting_count,
                   COUNT(r.id) FILTER (WHERE r.status = 'ATTENDED') AS attended_count,
                   COUNT(r.id) FILTER (WHERE r.status = 'NO_SHOW') AS no_show_count
            FROM events e
            JOIN users owner ON owner.id = e.organizer_id
                AND owner.role = 'ORGANIZER' AND owner.active = TRUE
            LEFT JOIN registrations r ON r.event_id = e.id
            WHERE e.organizer_id = ?
            """;

    private static final String GROUP_AND_ORDER = """
            GROUP BY e.id, e.title, e.status, e.capacity
            ORDER BY e.id
            """;

    private static final RowMapper<EventStatisticsResponse> STATISTICS_MAPPER =
            (rs, rowNum) -> EventStatisticsResponse.fromCounts(
                    rs.getLong("event_id"),
                    rs.getString("title"),
                    EventStatus.valueOf(rs.getString("event_status")),
                    rs.getInt("capacity"),
                    rs.getLong("confirmed_count"),
                    rs.getLong("waiting_count"),
                    rs.getLong("attended_count"),
                    rs.getLong("no_show_count"));

    private static final String PARTICIPANTS_SQL = """
            SELECT r.id AS registration_id,
                   r.student_id,
                   student.full_name,
                   r.status AS registration_status,
                   r.joined_at
            FROM events e
            JOIN users owner ON owner.id = e.organizer_id
                AND owner.role = 'ORGANIZER' AND owner.active = TRUE
            LEFT JOIN registrations r ON r.event_id = e.id
                AND r.status IN ('CONFIRMED', 'ATTENDED', 'NO_SHOW')
            LEFT JOIN users student ON student.id = r.student_id
            WHERE e.organizer_id = ? AND e.id = ?
            ORDER BY r.joined_at, r.id
            """;

    private final JdbcTemplate jdbc;

    public DashboardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<EventStatisticsResponse> findAllByOrganizerId(long organizerId) {
        return jdbc.query(STATISTICS_SQL + GROUP_AND_ORDER,
                STATISTICS_MAPPER, organizerId);
    }

    public Optional<EventStatisticsResponse> findStatistics(
            long organizerId, long eventId) {
        return jdbc.query(STATISTICS_SQL + " AND e.id = ?\n" + GROUP_AND_ORDER,
                STATISTICS_MAPPER, organizerId, eventId)
                .stream()
                .findFirst();
    }

    public Optional<List<ParticipantExportRow>> findParticipants(
            long organizerId, long eventId) {

        ResultSetExtractor<Optional<List<ParticipantExportRow>>> extractor = rs -> {
            // No row: the event does not exist or is not owned by this organizer.
            if (!rs.next()) {
                return Optional.empty();
            }

            List<ParticipantExportRow> rows = new ArrayList<>();
            do {
                Long registrationId = rs.getObject("registration_id", Long.class);

                // The LEFT JOIN preserves owned events with no eligible participants.
                if (registrationId != null) {
                    rows.add(new ParticipantExportRow(
                            registrationId,
                            rs.getLong("student_id"),
                            rs.getString("full_name"),
                            RegistrationStatus.valueOf(rs.getString("registration_status")),
                            rs.getObject("joined_at", OffsetDateTime.class).toInstant()));
                }
            } while (rs.next());

            return Optional.of(List.copyOf(rows));
        };

        return jdbc.query(PARTICIPANTS_SQL, extractor, organizerId, eventId);
    }
}
