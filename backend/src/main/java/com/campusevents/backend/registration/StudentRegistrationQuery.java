package com.campusevents.backend.registration;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.campusevents.backend.event.EventRepository;
import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationRepository;
import com.campusevents.registration.RegistrationStatus;
import com.campusevents.waitlist.WaitlistPolicy;

@Service
public class StudentRegistrationQuery {

    private final RegistrationRepository registrations;
    private final EventRepository events;

    private final Clock clock;

    public StudentRegistrationQuery(RegistrationRepository registrations, EventRepository events, Clock clock) {
        this.clock = clock;
        this.registrations = registrations;
        this.events = events;
    }

    public List<StudentRegistrationView> findByStudentId(long studentId) {
        return registrations.findByStudentId(studentId).stream()
                .sorted(Comparator.comparing(Registration::joinedAt).reversed()
                        .thenComparing(Registration::id, Comparator.reverseOrder()))
                .map(this::toView)
                .toList();
    }

    private StudentRegistrationView toView(Registration registration) {
        var event = events.findById(registration.eventId()).orElse(null);
        Integer position = null;
        if (registration.status() == RegistrationStatus.WAITLISTED) {
            var queuePosition = WaitlistPolicy.positionOf(registration,
                    registrations.findByEventId(registration.eventId()));
            if (queuePosition.isPresent()) {
                position = queuePosition.getAsInt();
            }
        }
        boolean cancellable = event != null && StudentCancellationPolicy.isAllowed(
                event.getStatus(), event.getCancellationDeadline(), clock.instant());
        return new StudentRegistrationView(registration.id(), registration.eventId(),
                event == null ? null : event.getTitle(), event == null ? null : event.getStartsAt(),
                registration.status(), position,
                cancellable && registration.status() == RegistrationStatus.WAITLISTED,
                cancellable && registration.status() == RegistrationStatus.CONFIRMED);
    }
}
