package com.edusmart.security;

import com.edusmart.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityIT extends IntegrationTest {

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/me/enrollments"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"));
        mvc.perform(get("/api/me/enrollments").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicEndpointsAreOpen() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/api/courses")).andExpect(status().isOk());
        mvc.perform(get("/api/settings/public")).andExpect(status().isOk());
    }

    @Test
    void rolesAreEnforced() throws Exception {
        String student = data.newStudent();
        String teacher = data.login("teacher@edusmart.dev");
        String admin = data.login("admin@edusmart.dev");

        mvc.perform(data.with(get("/api/teacher/courses"), student, null)).andExpect(status().isForbidden());
        mvc.perform(data.with(get("/api/admin/users"), student, null)).andExpect(status().isForbidden());
        mvc.perform(data.with(get("/api/admin/users"), teacher, null)).andExpect(status().isForbidden());
        mvc.perform(data.with(get("/api/teacher/courses"), teacher, null)).andExpect(status().isOk());
        mvc.perform(data.with(get("/api/admin/users"), admin, null)).andExpect(status().isOk());
        mvc.perform(data.with(get("/api/admin/analytics"), admin, null)).andExpect(status().isOk());
    }

    @Test
    void studentAnalyticsOnlyExposeTheCaller() throws Exception {
        String student = data.newStudent();
        mvc.perform(data.with(get("/api/me/analytics"), student, null)).andExpect(status().isOk());
        mvc.perform(data.with(get("/api/teacher/analytics"), student, null)).andExpect(status().isForbidden());
    }

    @Test
    void adminUserListNeverContainsPasswordHashes() throws Exception {
        String admin = data.login("admin@edusmart.dev");
        mvc.perform(data.with(get("/api/admin/users"), admin, null))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("$2a$"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("password"))));
    }
}
