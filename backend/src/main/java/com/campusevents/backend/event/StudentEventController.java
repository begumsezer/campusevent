

package com.campusevents.backend.event;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.List;

@RestController
@RequestMapping("/api/student/events")
@PreAuthorize("hasRole('STUDENT')")
public class StudentEventController {

    private final EventService eventService;
    private final EventCapacityService eventCapacityService;
    private final Clock clock;

    public StudentEventController(
            EventService eventService,
            EventCapacityService eventCapacityService,
            Clock clock) {

        this.eventService = eventService;
        this.eventCapacityService = eventCapacityService;
        this.clock = clock;
    }

    @GetMapping
    public List<StudentEventResponse> getPublishedEvents() {

        return eventService.getPublishedEvents(clock.instant())
                .stream()
                .map(event -> StudentEventResponse.from(
                        event,
                        eventCapacityService.occupiedCount(
                                event.getId()
                        )
                ))
                .toList();
    }
}
