package com.campusevents.backend.notification;

import java.util.List;

import com.campusevents.backend.auth.StudentIdentity;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@PreAuthorize("hasRole('STUDENT')")
public class StudentNotificationController {
    private final ObjectProvider<NotificationStore> stores;

    private final StudentIdentity students;

    public StudentNotificationController(ObjectProvider<NotificationStore> stores, StudentIdentity students) {
        this.students = students;
        this.stores = stores;
    }

    @GetMapping("/api/student/notifications")
    public List<StudentNotification> notifications(Authentication authentication) {
        NotificationStore store = stores.getIfAvailable();
        if (store == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Notifications are unavailable.");
        }
        return store.findByStudentId(students.requireId(authentication));
    }
}
