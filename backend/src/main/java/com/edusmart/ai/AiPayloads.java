package com.edusmart.ai;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.util.List;

/** Wire contract with the Python service (snake_case, mirrors the Pydantic schemas). */
public final class AiPayloads {
    private AiPayloads() {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ObjectivePayload(String code, String title) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GenerateQuizPayload(String courseTitle, String lessonTitle, String topic, String difficulty,
                                      int questionCount, List<String> questionTypes, List<ObjectivePayload> objectives,
                                      String material, List<String> avoidStatements, String language) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GeneratedOption(String text, boolean correct) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GeneratedQuestion(String type, String statement, String difficulty, List<GeneratedOption> options,
                                    List<String> acceptedAnswers, String explanation, String objectiveCode) {}

    /** Any extra field (e.g. a "status" the model might invent) is ignored: Spring decides the status. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GeneratedQuizPayload(List<GeneratedQuestion> questions, String provider, String model, Integer attempts) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ObjectivePerformance(String code, String title, BigDecimal mastery, String level, BigDecimal lastScore) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record QuizScore(String quizTitle, BigDecimal score, Boolean passed) {}

    /** Aggregated and anonymous: no name, e-mail or identifier of the student. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ExplainPerformancePayload(String courseTitle, BigDecimal overallAverage, int completedLessons,
                                            int totalLessons, List<ObjectivePerformance> objectives,
                                            List<QuizScore> recentScores) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PerformanceExplanation(String summary, List<String> strengths, List<String> focusAreas,
                                         List<String> studyTips, String provider, String model) {}
}
