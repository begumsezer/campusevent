package com.campusevents.backend.auth;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    // En az 256-bit (32+ karakter) test secret anahtarı
    private static final String TEST_SECRET = "campusevents-test-secret-key-at-least-32-chars!";
    private static final long EXPIRATION_SECONDS = 3600; // 1 saat

    @Test
    void generateToken_returnsValidTokenWithEmailAndRole() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(TEST_SECRET, EXPIRATION_SECONDS, fixedClock);

        String token = jwtService.generateToken("ali@mcbu.edu.tr", Role.STUDENT);

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("ali@mcbu.edu.tr");
        assertThat(jwtService.extractRole(token)).isEqualTo(Role.STUDENT);
    }

    @Test
    void isTokenValid_returnsFalseForExpiredToken() {
        Clock issueClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        JwtService issuer = new JwtService(TEST_SECRET, EXPIRATION_SECONDS, issueClock);
        String token = issuer.generateToken("ali@mcbu.edu.tr", Role.STUDENT);

        // 2 saat ileri sarıyoruz (1 saatlik token süresi dolmuş olmalı)
        Clock laterClock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
        JwtService validator = new JwtService(TEST_SECRET, EXPIRATION_SECONDS, laterClock);

        assertThat(validator.isTokenValid(token)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalseForInvalidOrTamperedToken() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(TEST_SECRET, EXPIRATION_SECONDS, fixedClock);

        assertThat(jwtService.isTokenValid("not.a.valid.jwt")).isFalse();
    }
}