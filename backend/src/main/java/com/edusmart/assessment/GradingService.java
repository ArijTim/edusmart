package com.edusmart.assessment;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pure grading rules (no database access), so they can be unit-tested exhaustively.
 * <pre>
 * SINGLE_CHOICE / TRUE_FALSE : p if S == C else 0
 * MULTIPLE_SELECT           : p × max(0, (|S ∩ C| − |S \ C|) / |C|)
 * SHORT_ANSWER              : p if normalize(text) matches an accepted answer, else PENDING_REVIEW
 * </pre>
 */
@Service
public class GradingService {

    public record Grade(BigDecimal awardedPoints, GradingStatus status, Boolean correct) {}

    public Grade grade(Question question, Set<Long> selectedOptionIds, String textAnswer) {
        BigDecimal points = question.getPoints();
        Set<Long> selected = selectedOptionIds == null ? Set.of() : selectedOptionIds;
        Set<Long> correctIds = question.getOptions().stream().filter(AnswerOption::isCorrect)
                .map(AnswerOption::getId).collect(Collectors.toSet());

        return switch (question.getType()) {
            case SINGLE_CHOICE, TRUE_FALSE -> {
                boolean ok = !selected.isEmpty() && selected.equals(correctIds);
                yield new Grade(ok ? points : zero(), GradingStatus.AUTO_GRADED, ok);
            }
            case MULTIPLE_SELECT -> {
                if (correctIds.isEmpty()) {
                    yield new Grade(zero(), GradingStatus.AUTO_GRADED, false);   // invalid key: never award points
                }
                long truePositives = selected.stream().filter(correctIds::contains).count();
                long falsePositives = selected.size() - truePositives;
                BigDecimal ratio = BigDecimal.valueOf(Math.max(0, truePositives - falsePositives))
                        .divide(BigDecimal.valueOf(correctIds.size()), 6, RoundingMode.HALF_UP);
                BigDecimal awarded = points.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
                yield new Grade(awarded, GradingStatus.AUTO_GRADED, selected.equals(correctIds));
            }
            case SHORT_ANSWER -> {
                String given = normalize(textAnswer);
                if (given.isEmpty()) {
                    yield new Grade(zero(), GradingStatus.AUTO_GRADED, false);   // blank answer: nothing to review
                }
                boolean match = question.getOptions().stream().anyMatch(o -> normalize(o.getText()).equals(given));
                yield match ? new Grade(points, GradingStatus.AUTO_GRADED, true)
                        : new Grade(zero(), GradingStatus.PENDING_REVIEW, null);
            }
        };
    }

    /** Trim, lower-case, collapse whitespace, strip trailing punctuation. */
    public static String normalize(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceAll("[.!?;:]+$", "").trim();
    }

    /** percent = earned / max × 100, rounded HALF_UP to 2 decimals. */
    public static BigDecimal percent(BigDecimal earned, BigDecimal max) {
        if (max == null || max.signum() == 0) return zero();
        return earned.multiply(BigDecimal.valueOf(100)).divide(max, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
