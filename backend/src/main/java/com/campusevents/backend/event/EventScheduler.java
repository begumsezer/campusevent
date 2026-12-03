

package com.campusevents.backend.event;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableScheduling
public class EventScheduler {

    private final EventService eventService;
    private final Clock clock;

    public EventScheduler(
            EventService eventService,
            Clock clock) {

        this.eventService = eventService;
        this.clock = clock;
    }

    @Scheduled(fixedRate = 1000)
    public void closeExpiredRegistrations() {

        eventService.closeExpiredRegistrations(
                clock.instant()
        );
    }
}
