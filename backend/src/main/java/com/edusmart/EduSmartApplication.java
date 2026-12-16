package com.edusmart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Authentication is JWT-only (see security.JwtAuthenticationFilter): Spring's default in-memory user
 * (with a generated password printed at startup) is never used, so its auto-configuration is excluded.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
public class EduSmartApplication {
    public static void main(String[] args) {
        SpringApplication.run(EduSmartApplication.class, args);
    }
}
