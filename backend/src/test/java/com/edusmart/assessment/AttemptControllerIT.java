package com.edusmart.assessment;

import com.edusmart.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.*;

import static com.edusmart.support.TestDataFactory.CHECKPOINT_QUIZ;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttemptControllerIT extends IntegrationTest {

    @Test
    void quizDeliveryNeverLeaksTheAnswerKey() throws Exception {
        String student = data.newStudent();
        long courseId = data.javaCourseId();
        data.enroll(student, courseId);
        long quizId = data.quizId(student, courseId, CHECKPOINT_QUIZ);

        String raw = mvc.perform(data.with(post("/api/quizzes/" + quizId + "/attempts"), student, null))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // Checked on the raw JSON, not on a DTO: a field added by mistake would be caught.
        assertThat(raw).doesNotContain("\"correct\"", "\"explanation\"", "acceptedAnswers", "accepted_answers");
        assertThat(json.readTree(raw).path("quiz").path("questions")).hasSize(8);
    }

    @Test
    void notEnrolledStudentCannotStartAQuiz() throws Exception {
        String enrolled = data.newStudent();
        long courseId = data.javaCourseId();
        data.enroll(enrolled, courseId);
        long quizId = data.quizId(enrolled, courseId, CHECKPOINT_QUIZ);
        String outsider = data.newStudent();
        mvc.perform(data.with(post("/api/quizzes/" + quizId + "/attempts"), outsider, null))
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(403, 404));
    }

    @Test
    void perfectSubmissionIsGradedServerSideAndCannotBeSubmittedTwice() throws Exception {
        String student = data.newStudent();
        long courseId = data.javaCourseId();
        data.enroll(student, courseId);
        long quizId = data.quizId(student, courseId, CHECKPOINT_QUIZ);
        JsonNode start = data.send(post("/api/quizzes/" + quizId + "/attempts"), student, null);
        long attemptId = start.path("attemptId").asLong();

        // The answer key comes from the teacher's editor view: the student payload has none.
        JsonNode editor = data.send(get("/api/teacher/quizzes/" + quizId), data.login("teacher@edusmart.dev"), null);
        List<Map<String, Object>> answers = new ArrayList<>();
        for (JsonNode q : editor.path("questions")) {
            List<Long> correct = new ArrayList<>();
            String text = null;
            for (JsonNode o : q.path("options")) {
                if (o.path("correct").asBoolean()) {
                    correct.add(o.path("id").asLong());
                    text = o.path("text").asText();
                }
            }
            Map<String, Object> a = new HashMap<>();
            a.put("questionId", q.path("id").asLong());
            if ("SHORT_ANSWER".equals(q.path("type").asText())) {
                a.put("textAnswer", "  " + text.toUpperCase() + ". ");   // normalised before matching
            } else {
                a.put("selectedOptionIds", correct);
            }
            answers.add(a);
        }

        JsonNode result = data.send(post("/api/attempts/" + attemptId + "/submit"), student, Map.of("answers", answers));
        assertThat(result.path("status").asText()).isEqualTo("GRADED");
        assertThat(result.path("scorePercent").decimalValue()).isEqualByComparingTo("100");
        assertThat(result.path("passed").asBoolean()).isTrue();
        assertThat(result.path("objectives").size()).isGreaterThan(0);

        mvc.perform(data.with(post("/api/attempts/" + attemptId + "/submit"), student, Map.of("answers", answers)))
                .andExpect(status().isConflict());

        String other = data.newStudent();
        mvc.perform(data.with(get("/api/attempts/" + attemptId), other, null)).andExpect(status().isNotFound());

        // The adaptive engine reacted to real evidence: the course learning path exists now.
        JsonNode path = data.send(get("/api/me/courses/" + courseId + "/learning-path"), student, null);
        assertThat(path.isMissingNode()).isFalse();
    }

    @Test
    void answersOfAnotherQuizAreIgnoredAndTheScoreIsZero() throws Exception {
        String student = data.newStudent();
        long courseId = data.javaCourseId();
        data.enroll(student, courseId);
        long quizId = data.quizId(student, courseId, CHECKPOINT_QUIZ);
        long attemptId = data.send(post("/api/quizzes/" + quizId + "/attempts"), student, null).path("attemptId").asLong();

        Map<String, Object> forged = Map.of("questionId", 999_999L, "selectedOptionIds", List.of(1L));
        mvc.perform(data.with(post("/api/attempts/" + attemptId + "/submit"), student, Map.of("answers", List.of(forged))))
                .andExpect(r -> {
                    int s = r.getResponse().getStatus();
                    if (s == 200) {
                        assertThat(json.readTree(r.getResponse().getContentAsString()).path("scorePercent").decimalValue())
                                .isEqualByComparingTo("0");
                    } else {
                        assertThat(s).isEqualTo(400);
                    }
                });
    }
}
