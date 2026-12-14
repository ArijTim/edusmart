package com.edusmart.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Typed configuration bound from the {@code app.*} keys of application.yml (themselves fed by env vars). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Storage storage, Ai ai, boolean seedDemo) {

    public record Jwt(String secret, long accessTtlMinutes, long refreshTtlDays, boolean cookieSecure) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Storage(String uploadDir) {}

    public record Ai(String baseUrl, String internalToken, int timeoutSeconds, int generationsPerHour,
                     int maxContextChars) {}
}
