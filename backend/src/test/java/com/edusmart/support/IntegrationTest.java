package com.edusmart.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Base of every *IT: the real application against a real PostgreSQL 16 (Testcontainers), with the
 * Flyway migrations and the demo seed. One container for the whole run (singleton pattern), so the
 * Spring context cache stays valid across test classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("edusmart").withUsername("edusmart").withPassword("edusmart_test");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) throws Exception {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        Path uploads = Files.createTempDirectory("edusmart-it-uploads");
        r.add("app.storage.upload-dir", uploads::toString);
        r.add("app.seed-demo", () -> "true");
        r.add("app.ai.base-url", () -> "http://localhost:1");   // never a real AI call from tests
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;
    protected TestDataFactory data;

    @BeforeEach
    void initFactory() {
        data = new TestDataFactory(mvc, json);
    }
}
