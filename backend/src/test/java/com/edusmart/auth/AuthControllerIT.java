package com.edusmart.auth;

import com.edusmart.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerIT extends IntegrationTest {

    private Map<String, String> registration(String email, String password) {
        return Map.of("email", email, "password", password, "firstName", "Ada", "lastName", "Lovelace");
    }

    @Test
    void registerCreatesAStudentAndSetsAnHttpOnlyRefreshCookie() throws Exception {
        String email = "ada-" + UUID.randomUUID() + "@edusmart.dev";
        MvcResult r = mvc.perform(data.with(post("/api/auth/register"), null, registration(email, "Analytical1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();
        String setCookie = r.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("edusmart_refresh=", "HttpOnly", "SameSite=Strict", "Path=/api/auth");
        assertThat(r.getResponse().getContentAsString()).doesNotContain("refresh");
    }

    @Test
    void registrationRejectsDuplicatesAndWeakPasswords() throws Exception {
        String email = "dup-" + UUID.randomUUID() + "@edusmart.dev";
        mvc.perform(data.with(post("/api/auth/register"), null, registration(email, "Analytical1"))).andExpect(status().isCreated());
        mvc.perform(data.with(post("/api/auth/register"), null, registration(email.toUpperCase(), "Analytical1")))
                .andExpect(status().isConflict());
        mvc.perform(data.with(post("/api/auth/register"), null, registration("weak-" + email, "password")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithWrongPasswordIsUnauthorizedWithoutDetail() throws Exception {
        mvc.perform(data.with(post("/api/auth/login"), null, Map.of("email", "student@edusmart.dev", "password", "Wrong-pass1")))
                .andExpect(status().isUnauthorized());
        mvc.perform(data.with(post("/api/auth/login"), null, Map.of("email", "nobody@edusmart.dev", "password", "Wrong-pass1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meRequiresAValidAccessToken() throws Exception {
        String token = data.login("teacher@edusmart.dev");
        mvc.perform(data.with(get("/api/auth/me"), token, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("teacher@edusmart.dev"))
                .andExpect(jsonPath("$.role").value("TEACHER"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTheCookieAndLogoutRevokesIt() throws Exception {
        MvcResult login = mvc.perform(data.with(post("/api/auth/login"), null,
                Map.of("email", "student2@edusmart.dev", "password", "EduSmart2026"))).andReturn();
        Cookie first = login.getResponse().getCookie("edusmart_refresh");
        assertThat(first).isNotNull();
        assertThat(first.isHttpOnly()).isTrue();

        MvcResult refreshed = mvc.perform(post("/api/auth/refresh").cookie(first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn();
        Cookie second = refreshed.getResponse().getCookie("edusmart_refresh");
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        mvc.perform(post("/api/auth/logout").cookie(second)).andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/auth/refresh").cookie(second)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
    }
}
