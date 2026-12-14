package com.edusmart.assessment;

import com.edusmart.lesson.ContentDtos.ObjectiveRef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AssessmentDtos {
    private AssessmentDtos() {}

    // ------------------------------------------------------------------ teacher authoring

    public record QuizRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 1000) String description,
            Long moduleId,
            Long lessonId,
            @NotNull QuizKind kind,
            @NotNull Difficulty difficulty,
            @Min(1) @Max(300) Integer durationMinutes,
            @NotNull @Min(0) @Max(100) Integer passingScore,
            @Min(1) @Max(20) Integer maxAttempts,
            boolean shuffleQuestions,
            boolean showAnswersAfterSubmit) {}

    public record OptionInput(@NotBlank @Size(max = 1000) String text, boolean correct) {}

    public record QuestionRequest(
            @NotNull QuestionType type,
            @NotBlank @Size(max = 5000) String statement,
            @Size(max = 5000) String explanation,
            @NotNull Difficulty difficulty,
            @NotNull @DecimalMin("0.25") @DecimalMax("100") BigDecimal points,
            Long objectiveId,
            @NotNull @Size(max = 10) List<@Valid OptionInput> options) {}

    /** Teacher view: contains the answer key. Only served under /api/teacher/**. */
    public record EditorOptionDto(Long id, String text, boolean correct, int position) {}

    public record EditorQuestionDto(Long id, QuestionType type, String statement, String explanation,
                                    Difficulty difficulty, BigDecimal points, int position, ObjectiveRef objective,
                                    List<EditorOptionDto> options) {}

    public record QuizSummaryDto(Long id, Long courseId, String courseTitle, Long moduleId, Long lessonId,
                                 String title, String description, QuizKind kind, Difficulty difficulty,
                                 QuizStatus status, QuizSource source, Integer durationMinutes, int passingScore,
                                 int maxAttempts, boolean shuffleQuestions, boolean showAnswersAfterSubmit,
                                 int questionCount, BigDecimal totalPoints, boolean hasAttempts,
                                 Instant publishedAt, Instant updatedAt) {}

    public record QuizEditorDto(QuizSummaryDto quiz, List<EditorQuestionDto> questions) {}

    // ------------------------------------------------------------------ delivery (NO answer key)

    /** Option as sent to a student taking the quiz: deliberately no "correct" field. */
    public record DeliveredOptionDto(Long id, String text) {}

    /** Question as sent to a student: no explanation, no accepted answers, no correctness. */
    public record DeliveredQuestionDto(Long id, QuestionType type, String statement, BigDecimal points,
                                       List<DeliveredOptionDto> options) {}

    public record QuizDeliveryDto(Long id, String title, String description, Integer durationMinutes,
                                  int passingScore, List<DeliveredQuestionDto> questions) {}

    public record AttemptStartDto(Long attemptId, int attemptNumber, Instant startedAt, Instant expiresAt,
                                  QuizDeliveryDto quiz) {}

    /** What a student sees before starting: rules and their own history. */
    public record StudentAttemptSummaryDto(Long id, int attemptNumber, AttemptStatus status, BigDecimal scorePercent,
                                           Boolean passed, Instant startedAt, Instant submittedAt) {}

    public record StudentQuizDto(Long id, Long courseId, String courseTitle, String title, String description,
                                 QuizKind kind, Difficulty difficulty, Integer durationMinutes, int passingScore,
                                 int maxAttempts, int questionCount, int attemptsUsed, Long inProgressAttemptId,
                                 BigDecimal bestScore, Boolean passed, List<StudentAttemptSummaryDto> attempts) {}

    // ------------------------------------------------------------------ submission & results

    public record AnswerSubmission(@NotNull Long questionId, @Size(max = 10) List<@NotNull Long> selectedOptionIds,
                                   @Size(max = 2000) String textAnswer) {}

    public record SubmitAttemptRequest(@NotNull @Size(max = 200) List<@Valid AnswerSubmission> answers) {}

    /** {@code correct} is null when the quiz does not reveal answers. */
    public record ResultOptionDto(Long id, String text, Boolean correct) {}

    public record QuestionResultDto(Long questionId, QuestionType type, String statement, BigDecimal points,
                                    BigDecimal awardedPoints, GradingStatus gradingStatus, Boolean correct,
                                    List<Long> selectedOptionIds, String textAnswer, String feedback,
                                    List<ResultOptionDto> options, String explanation, List<String> acceptedAnswers,
                                    ObjectiveRef objective) {}

    public record ObjectiveScoreDto(Long objectiveId, String code, String title, BigDecimal earned,
                                    BigDecimal possible, BigDecimal percent) {}

    public record AttemptResultDto(Long id, Long quizId, String quizTitle, Long courseId, String courseTitle,
                                   String studentName, int attemptNumber, AttemptStatus status, Instant startedAt,
                                   Instant submittedAt, boolean late, BigDecimal earnedPoints, BigDecimal maxPoints,
                                   BigDecimal scorePercent, Boolean passed, int passingScore, boolean answersRevealed,
                                   int attemptsLeft, List<QuestionResultDto> questions,
                                   List<ObjectiveScoreDto> objectives) {}

    public record AttemptListItemDto(Long id, Long quizId, String quizTitle, Long courseId, String courseTitle,
                                     Long studentId, String studentName, int attemptNumber, AttemptStatus status,
                                     BigDecimal scorePercent, Boolean passed, boolean late, Instant submittedAt) {}

    // ------------------------------------------------------------------ manual review

    public record PendingAnswerDto(Long answerId, Long attemptId, Long quizId, String quizTitle, Long courseId,
                                   String studentName, String statement, BigDecimal points, String textAnswer,
                                   List<String> acceptedAnswers, Instant submittedAt) {}

    public record ManualGradeRequest(@NotNull @DecimalMin("0") BigDecimal awardedPoints,
                                     @Size(max = 1000) String feedback) {}
}
