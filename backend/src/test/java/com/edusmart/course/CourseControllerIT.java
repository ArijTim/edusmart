package com.edusmart.course;

import com.edusmart.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CourseControllerIT extends IntegrationTest {

    private static Map<String, Object> course(String title) {
        return Map.of("title", title, "summary", "A short summary", "description", "Long description",
                "difficulty", "BEGINNER", "language", "en");
    }

    @Test
    void publicCatalogListsOnlyPublishedCourses() throws Exception {
        JsonNode page = data.send(get("/api/courses"), null, null);
        assertThat(page.path("totalElements").asLong()).isGreaterThanOrEqualTo(2);
        page.path("content").forEach(c -> assertThat(c.path("status").asText("PUBLISHED")).isEqualTo("PUBLISHED"));
        mvc.perform(get("/api/courses/" + data.javaCourseId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.card.title").value("Java Fundamentals"));
    }

    @Test
    void teacherCreatesADraftThatStaysOutOfTheCatalog() throws Exception {
        String teacher = data.login("teacher@edusmart.dev");
        String title = "Draft course " + System.nanoTime();
        JsonNode created = data.send(post("/api/teacher/courses"), teacher, course(title));
        long id = created.path("card").path("id").asLong();
        assertThat(created.path("card").path("status").asText()).isEqualTo("DRAFT");

        JsonNode catalog = data.send(get("/api/courses").param("q", title), null, null);
        assertThat(catalog.path("totalElements").asLong()).isZero();
        mvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());
        mvc.perform(data.with(get("/api/teacher/courses/" + id + "/content"), teacher, null)).andExpect(status().isOk());
    }

    @Test
    void onlyTheOwnerOrAnAdminCanEditACourse() throws Exception {
        String owner = data.login("teacher@edusmart.dev");
        long id = data.send(post("/api/teacher/courses"), owner, course("Owned " + System.nanoTime())).path("card").path("id").asLong();

        String otherTeacher = data.login("teacher2@edusmart.dev");
        mvc.perform(data.with(put("/api/teacher/courses/" + id), otherTeacher, course("Hijacked")))
                .andExpect(status().isForbidden());
        mvc.perform(data.with(delete("/api/teacher/courses/" + id), otherTeacher, null)).andExpect(status().isForbidden());

        String admin = data.login("admin@edusmart.dev");
        mvc.perform(data.with(put("/api/teacher/courses/" + id), admin, course("Renamed by admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.card.title").value("Renamed by admin"));
    }

    @Test
    void studentsCannotManageCourses() throws Exception {
        String student = data.newStudent();
        mvc.perform(data.with(post("/api/teacher/courses"), student, course("Nope"))).andExpect(status().isForbidden());
    }

    @Test
    void invalidCourseIsRejectedWithFieldErrors() throws Exception {
        String teacher = data.login("teacher@edusmart.dev");
        mvc.perform(data.with(post("/api/teacher/courses"), teacher, Map.of("title", "", "difficulty", "BEGINNER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enrollmentIsIdempotentlyGuarded() throws Exception {
        String student = data.newStudent();
        long courseId = data.javaCourseId();
        mvc.perform(data.with(post("/api/courses/" + courseId + "/enroll"), student, null)).andExpect(status().isCreated());
        mvc.perform(data.with(post("/api/courses/" + courseId + "/enroll"), student, null)).andExpect(status().isConflict());
        JsonNode mine = data.send(get("/api/me/enrollments"), student, null);
        assertThat(mine.toString()).contains("Java Fundamentals");
    }
}
