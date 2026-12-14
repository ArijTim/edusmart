package com.edusmart.security;

import com.edusmart.config.AppProperties;
import com.edusmart.user.Role;
import com.edusmart.user.RoleName;
import com.edusmart.user.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {
    static final String SECRET = "test-secret-test-secret-test-secret-0123";

    static JwtService service(String secret, long ttlMinutes) {
        return new JwtService(new AppProperties(new AppProperties.Jwt(secret, ttlMinutes, 7, false),
                null, null, null, false));
    }

    static User user() {
        Role role = new Role();
        ReflectionTestUtils.setField(role, "name", RoleName.TEACHER);
        User u = new User();
        u.setId(42L);
        u.setEmail("teacher@edusmart.dev");
        u.setRole(role);
        return u;
    }

    @Test
    void roundTrip() {
        JwtService jwt = service(SECRET, 15);
        AuthUser principal = jwt.parse(jwt.generateAccessToken(user())).orElseThrow();
        assertThat(principal.id()).isEqualTo(42L);
        assertThat(principal.email()).isEqualTo("teacher@edusmart.dev");
        assertThat(principal.role()).isEqualTo(RoleName.TEACHER);
        assertThat(jwt.accessTtlSeconds()).isEqualTo(900);
    }

    @Test
    void rejectsTamperedAndForeignTokens() {
        JwtService jwt = service(SECRET, 15);
        String token = jwt.generateAccessToken(user());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertThat(jwt.parse(tampered)).isEmpty();
        assertThat(service("another-secret-another-secret-0123456789", 15).parse(token)).isEmpty();
        assertThat(jwt.parse("not.a.jwt")).isEmpty();
        assertThat(jwt.parse("")).isEmpty();
    }

    @Test
    void rejectsExpiredTokens() {
        String expired = Jwts.builder().subject("42").claim("email", "x@y.z").claim("role", "STUDENT")
                .issuedAt(Date.from(Instant.now().minusSeconds(3600)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();
        assertThat(service(SECRET, 15).parse(expired)).isEmpty();
    }

    @Test
    void refusesShortSecrets() {
        assertThatThrownBy(() -> service("too-short", 15)).isInstanceOf(IllegalStateException.class);
    }
}
