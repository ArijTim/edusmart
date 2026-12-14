package com.edusmart.ai;

import com.edusmart.assessment.Difficulty;
import com.edusmart.assessment.QuestionType;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class AiDtos {
    private AiDtos() {}

    public record GenerateQuizRequest(
            @NotNull Long courseId,
            Long moduleId,
            Long lessonId,
            @NotBlank @Size(max = 255) String topic,
            @NotNull Difficulty difficulty,
            @NotNull @Min(1) @Max(20) Integer questionCount,
            @NotEmpty @Size(max = 4) List<@NotNull QuestionType> questionTypes,
            @Size(max = 200) String title) {}

    public record RegenerateQuestionRequest(QuestionType type) {}

    public record GenerationDto(Long id, Long courseId, String courseTitle, String topic, Difficulty difficulty,
                                int questionCount, String questionTypes, AiQuizGeneration.Status status, String provider,
                                String model, String errorMessage, Long quizId, Long durationMs, Instant createdAt) {
        static GenerationDto from(AiQuizGeneration g) {
            return new GenerationDto(g.getId(), g.getCourse().getId(), g.getCourse().getTitle(), g.getTopic(),
                    g.getDifficulty(), g.getQuestionCount(), g.getQuestionTypes(), g.getStatus(), g.getProvider(),
                    g.getModel(), g.getErrorMessage(), g.getQuiz() == null ? null : g.getQuiz().getId(),
                    g.getDurationMs(), g.getCreatedAt());
        }
    }

    public record GenerationResultDto(GenerationDto generation, Long quizId, int questionsCreated, int questionsRejected) {}

    public record PerformanceExplanationDto(Long courseId, String courseTitle, String summary, List<String> strengths,
                                            List<String> focusAreas, List<String> studyTips, String generatedBy,
                                            Instant generatedAt) {}
}
