package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.*;
import com.edusmart.lesson.ContentDtos.ObjectiveRef;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class QuizMapper {

    public QuizSummaryDto toSummary(Quiz q, boolean hasAttempts) {
        BigDecimal total = q.getQuestions().stream().map(Question::getPoints).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new QuizSummaryDto(q.getId(), q.getCourse().getId(), q.getCourse().getTitle(),
                q.getModule() == null ? null : q.getModule().getId(),
                q.getLesson() == null ? null : q.getLesson().getId(),
                q.getTitle(), q.getDescription(), q.getKind(), q.getDifficulty(), q.getStatus(), q.getSource(),
                q.getDurationMinutes(), q.getPassingScore(), q.getMaxAttempts(), q.isShuffleQuestions(),
                q.isShowAnswersAfterSubmit(), q.getQuestions().size(), total, hasAttempts, q.getPublishedAt(),
                q.getUpdatedAt());
    }

    public EditorQuestionDto toEditor(Question q) {
        return new EditorQuestionDto(q.getId(), q.getType(), q.getStatement(), q.getExplanation(), q.getDifficulty(),
                q.getPoints(), q.getPosition(),
                q.getLearningObjective() == null ? null : ObjectiveRef.from(q.getLearningObjective()),
                q.getOptions().stream().map(o -> new EditorOptionDto(o.getId(), o.getText(), o.isCorrect(),
                        o.getPosition())).toList());
    }

    /** The ONLY way questions are converted for students taking a quiz: the key is never copied. */
    public DeliveredQuestionDto toDelivered(Question q, java.util.List<AnswerOption> orderedOptions) {
        var options = q.getType() == QuestionType.SHORT_ANSWER
                ? java.util.List.<DeliveredOptionDto>of()          // accepted answers stay on the server
                : orderedOptions.stream().map(o -> new DeliveredOptionDto(o.getId(), o.getText())).toList();
        return new DeliveredQuestionDto(q.getId(), q.getType(), q.getStatement(), q.getPoints(), options);
    }
}
