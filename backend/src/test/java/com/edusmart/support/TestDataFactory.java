package com.edusmart.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Builds test data through the public API, so every IT exercises the same paths as the frontend. */
public class TestDataFactory {
    public static final String DEMO_PASSWORD = "EduSmart2026";
    public static final String JAVA_COURSE = "Java Fundamentals";
    public static final String CHECKPOINT_QUIZ = "OOP Checkpoint";

    private final MockMvc mvc;
    private final ObjectMapper json;

    public TestDataFactory(MockMvc mvc, ObjectMapper json) {
        this.mvc = mvc;
        this.json = json;
    }

    public String login(String email) throws Exception {
        return send(post("/api/auth/login"), null, Map.of("email", email, "password", DEMO_PASSWORD))
                .path("accessToken").asText();
    }

    /** A brand-new student (unique e-mail), so tests never share attempts or enrollments. */
    public String newStudent() throws Exception {
        String email = "it-" + UUID.randomUUID() + "@edusmart.dev";
        return send(post("/api/auth/register"), null, Map.of("email", email, "password", "Student2026",
                "firstName", "Test", "lastName", "Student")).path("accessToken").asText();
    }

    public long javaCourseId() throws Exception {
        for (JsonNode c : send(get("/api/courses").param("q", "Java"), null, null).path("content")) {
            if (JAVA_COURSE.equals(c.path("title").asText())) return c.path("id").asLong();
        }
        throw new IllegalStateException("Demo course not found");
    }

    public void enroll(String token, long courseId) throws Exception {
        send(post("/api/courses/" + courseId + "/enroll"), token, null);
    }

    public long quizId(String token, long courseId, String title) throws Exception {
        for (JsonNode q : send(get("/api/courses/" + courseId + "/quizzes"), token, null)) {
            if (title.equals(q.path("title").asText())) return q.path("id").asLong();
        }
        throw new IllegalStateException("Quiz not found: " + title);
    }

    /** Performs a request expecting 2xx and returns the parsed body (or an empty node). */
    public JsonNode send(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
        MvcResult r = mvc.perform(with(req, token, body)).andReturn();
        int status = r.getResponse().getStatus();
        String content = r.getResponse().getContentAsString();
        if (status >= 300) {
            throw new AssertionError("HTTP " + status + " for " + r.getRequest().getRequestURI() + ": " + content);
        }
        return content.isBlank() ? json.createObjectNode() : json.readTree(content);
    }

    public MockHttpServletRequestBuilder with(MockHttpServletRequestBuilder req, String token, Object body)
            throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return req;
    }
}
