package com.campusevents.backend.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthServiceTest {

    private static final String TEST_SECRET = "campusevents-test-secret-key-at-least-32-chars!";

    private InMemoryUserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        passwordEncoder = new BCryptPasswordEncoder(10); // cost >= 10 (NFR-4 / SCRUM-19)
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        jwtService = new JwtService(TEST_SECRET, 3600, fixedClock);
        authService = new AuthService(userRepository, passwordEncoder, jwtService);

        String hashedPassword = passwordEncoder.encode("Secret123!");
        userRepository.save(new User(null, "ali@mcbu.edu.tr", hashedPassword, "Ali Yılmaz", Role.STUDENT, true));
        userRepository.save(new User(null, "pasif@mcbu.edu.tr", hashedPassword, "Pasif Kullanıcı", Role.STUDENT, false));
    }

    @Test
    void login_withValidCredentials_returnsValidJwt() {
        String token = authService.login("ali@mcbu.edu.tr", "Secret123!");

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("ali@mcbu.edu.tr");
        assertThat(jwtService.extractRole(token)).isEqualTo(Role.STUDENT);
    }

    @Test
    void login_withWrongPassword_throwsInvalidCredentialsException() {
        assertThatThrownBy(() -> authService.login("ali@mcbu.edu.tr", "WrongPass!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withUnknownEmail_throwsInvalidCredentialsException() {
        assertThatThrownBy(() -> authService.login("yok@mcbu.edu.tr", "Secret123!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withInactiveUser_throwsInvalidCredentialsException() {
        assertThatThrownBy(() -> authService.login("pasif@mcbu.edu.tr", "Secret123!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void storedPassword_usesBcryptWithCostFactorAtLeast10() {
        User user = userRepository.findByEmail("ali@mcbu.edu.tr").orElseThrow();

        // BCrypt hash formatı: $2a$<cost>$...
        assertThat(user.getPasswordHash()).startsWith("$2a$10$");
        assertThat(passwordEncoder.matches("Secret123!", user.getPasswordHash())).isTrue();
    }
}