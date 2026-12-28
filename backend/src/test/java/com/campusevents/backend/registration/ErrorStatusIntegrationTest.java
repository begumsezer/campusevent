package com.campusevents.backend.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.campusevents.backend.auth.JwtService;
import com.campusevents.backend.auth.Role;

/** Runs on a real port because MockMvc does not perform the servlet container's error dispatch. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("postgres")
class ErrorStatusIntegrationTest extends PostgresRegistrationTestSupport {

    private final HttpClient client = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JwtService jwtService;

    private long organizerId;
    private String studentToken;

    @BeforeEach
    void prepareAccounts() {
        deleteAll();
        organizerId = insertUser("organizer@example.test", "ORGANIZER", "Organizer");
        insertUser("student@example.test", "STUDENT", "Student");
        studentToken = jwtService.generateToken("student@example.test", Role.STUDENT);
    }

    @Test
    void wrongRoleIsForbidden() throws Exception {
        assertThat(send("GET", "/api/admin/organizers", studentToken).statusCode()).isEqualTo(403);
    }

    @Test
    void missingEventIsNotFound() throws Exception {
        assertThat(send("POST", "/api/student/events/999999/registrations", studentToken).statusCode())
                .isEqualTo(404);
    }

    @Test
    void missingTokenIsStillUnauthorized() throws Exception {
        assertThat(send("GET", "/api/student/events", null).statusCode()).isEqualTo(401);
    }

    @Test
    void overlappingEventIsAConflictWithItsOwnCode() throws Exception {
        var first = publishOpenEvent(organizerId, "First event", 5);
        var second = publishOpenEvent(organizerId, "Second event", 5);

        assertThat(send("POST", "/api/student/events/" + first.getId() + "/registrations", studentToken)
                .statusCode()).isEqualTo(201);

        HttpResponse<String> response =
                send("POST", "/api/student/events/" + second.getId() + "/registrations", studentToken);
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("OVERLAPPING_EVENT_REGISTRATION");
    }

    private HttpResponse<String> send(String method, String path, String token)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
