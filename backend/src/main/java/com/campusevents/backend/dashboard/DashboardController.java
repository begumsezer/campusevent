
package com.campusevents.backend.dashboard;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/organizer")
@PreAuthorize("hasRole('ORGANIZER')")
public class DashboardController {

    private static final MediaType CSV_UTF8 =
            new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard/statistics")
    public ResponseEntity<List<EventStatisticsResponse>> dashboard(
            Authentication authentication) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(dashboardService.getDashboard(
                        email(authentication)
                ));
    }

    @GetMapping("/events/{eventId:[0-9]+}/statistics")
    public ResponseEntity<EventStatisticsResponse> statistics(
            @PathVariable("eventId") long eventId,
            Authentication authentication) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(dashboardService.getStatistics(
                        email(authentication),
                        eventId
                ));
    }

    @GetMapping(
            value = "/events/{eventId:[0-9]+}/participants/export",
            produces = "text/csv"
    )
    public ResponseEntity<byte[]> export(
            @PathVariable("eventId") long eventId,
            Authentication authentication) {

        byte[] csv = dashboardService.exportParticipants(
                email(authentication),
                eventId
        );

        String filename =
                "event-" + eventId + "-participants.csv";

        return ResponseEntity.ok()
                .contentType(CSV_UTF8)
                .contentLength(csv.length)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename)
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .body(csv);
    }

    private String email(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        return authentication.getName();
    }
}
