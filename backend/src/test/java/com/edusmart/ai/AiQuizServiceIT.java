package com.edusmart.ai;

import com.edusmart.ai.AiPayloads.GeneratedOption;
import com.edusmart.ai.AiPayloads.GeneratedQuestion;
import com.edusmart.ai.AiPayloads.GeneratedQuizPayload;
import com.edusmart.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spring side of AI generation, with the Python service replaced by a Mockito mock. */
class AiQuizServiceIT extends IntegrationTest {

    @MockitoBean
    AiServiceClient aiClient;

    private static GeneratedQuestion singleChoice(String statement, boolean twoCorrect) {
        return new GeneratedQuestion("SINGLE_CHOICE", statement, "MEDIUM",
                List.of(new GeneratedOption("Runtime class", true), new GeneratedOption("Declared type", twoCorrect),
                        new GeneratedOption("Random", false)),
                List.of(), "Dynamic dispatch.", "OOP-3");
    }

    private Map<String, Object> request(long courseId) {
        return Map.of("courseId", courseId, "topic", "polymorphism", "difficulty", "MEDIUM", "questionCount", 2,
                "questionTypes", List.of("SINGLE_CHOICE", "TRUE_FALSE"));
    }

    @Test
    void generatedQuizIsAlwaysADraftAndInvalidQuestionsAreDropped() throws Exception {
        when(aiClient.generateQuiz(any())).thenReturn(new GeneratedQuizPayload(List.of(
                singleChoice("Which implementation runs for an overridden method?", false),
                singleChoice("Broken key: two correct options?", true),
                new GeneratedQuestion("ESSAY", "Not an allowed type", "MEDIUM", List.of(), List.of(), "x", null)),
                "scripted", "scripted-1", 1));
        String teacher = data.login("teacher@edusmart.dev");
        long courseId = data.javaCourseId();

        JsonNode result = data.send(post("/api/teacher/ai/quiz-generations"), teacher, request(courseId));
        assertThat(result.path("questionsCreated").asInt()).isEqualTo(1);
        assertThat(result.path("questionsRejected").asInt()).isEqualTo(2);
        assertThat(result.path("generation").path("status").asText()).isEqualTo("SUCCEEDED");

        long quizId = result.path("quizId").asLong();
        JsonNode editor = data.send(get("/api/teacher/quizzes/" + quizId), teacher, null);
        assertThat(editor.path("quiz").path("status").asText()).isEqualTo("DRAFT");
        assertThat(editor.path("quiz").path("source").asText()).isEqualTo("AI");
        assertThat(editor.path("questions").get(0).path("objective").path("code").asText()).isEqualTo("OOP-3");

        // A draft is invisible to students, even enrolled ones.
        String student = data.newStudent();
        data.enroll(student, courseId);
        mvc.perform(data.with(get("/api/quizzes/" + quizId), student, null)).andExpect(status().isNotFound());
    }

    @Test
    void aiFailureReturns502AndRecordsAFailedGeneration() throws Exception {
        when(aiClient.generateQuiz(any())).thenThrow(new AiServiceException("The AI provider did not answer in time, please retry"));
        String teacher = data.login("teacher@edusmart.dev");

        mvc.perform(data.with(post("/api/teacher/ai/quiz-generations"), teacher, request(data.javaCourseId())))
                .andExpect(status().isBadGateway());
        JsonNode history = data.send(get("/api/teacher/ai/quiz-generations"), teacher, null);
        JsonNode items = history.has("content") ? history.path("content") : history;
        assertThat(items.get(0).path("status").asText()).isEqualTo("FAILED");
        assertThat(items.get(0).path("quizId").isMissingNode() || items.get(0).path("quizId").isNull()).isTrue();
    }

    @Test
    void onlyTheCourseOwnerCanGenerate() throws Exception {
        String other = data.login("teacher2@edusmart.dev");
        mvc.perform(data.with(post("/api/teacher/ai/quiz-generations"), other, request(data.javaCourseId())))
                .andExpect(status().isForbidden());
        String student = data.newStudent();
        mvc.perform(data.with(post("/api/teacher/ai/quiz-generations"), student, request(data.javaCourseId())))
                .andExpect(status().isForbidden());
    }
}
