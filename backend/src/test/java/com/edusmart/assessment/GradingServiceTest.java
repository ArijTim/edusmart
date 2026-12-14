package com.edusmart.assessment;

import com.edusmart.assessment.GradingService.Grade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GradingServiceTest {
    private final GradingService grading = new GradingService();

    /** Builds a question whose options have ids 1..n; {@code correct} lists the correct ids. */
    static Question question(QuestionType type, String points, int optionCount, Set<Long> correct, String... texts) {
        Question q = new Question();
        q.setType(type);
        q.setPoints(new BigDecimal(points));
        for (int i = 1; i <= optionCount; i++) {
            AnswerOption o = new AnswerOption();
            o.setId((long) i);
            o.setText(texts.length >= i ? texts[i - 1] : "Option " + i);
            o.setCorrect(correct.contains((long) i));
            q.getOptions().add(o);
        }
        return q;
    }

    @Test
    void singleChoiceIsAllOrNothing() {
        Question q = question(QuestionType.SINGLE_CHOICE, "2", 4, Set.of(3L));
        assertThat(grading.grade(q, Set.of(3L), null)).isEqualTo(new Grade(new BigDecimal("2"), GradingStatus.AUTO_GRADED, true));
        Grade wrong = grading.grade(q, Set.of(1L), null);
        assertThat(wrong.awardedPoints()).isEqualByComparingTo("0");
        assertThat(wrong.correct()).isFalse();
        assertThat(grading.grade(q, Set.of(), null).correct()).isFalse();
        assertThat(grading.grade(q, Set.of(3L, 1L), null).correct()).isFalse();
        assertThat(grading.grade(q, null, null).awardedPoints()).isEqualByComparingTo("0");
    }

    @Test
    void trueFalseUsesTheSameRule() {
        Question q = question(QuestionType.TRUE_FALSE, "1", 2, Set.of(1L), "True", "False");
        assertThat(grading.grade(q, Set.of(1L), null).correct()).isTrue();
        assertThat(grading.grade(q, Set.of(2L), null).correct()).isFalse();
    }

    /** p · max(0, (|S∩C| − |S\C|) / |C|) with p = 3 and C = {1, 2}. */
    @ParameterizedTest(name = "selected {0} -> {1} points")
    @CsvSource({
            "'1,2', 3.00, true",
            "'1', 1.50, false",
            "'1,3', 0.00, false",
            "'1,2,3', 1.50, false",
            "'3,4', 0.00, false",
            "'', 0.00, false"
    })
    void multipleSelectPartialCredit(String selected, String expected, boolean correct) {
        Question q = question(QuestionType.MULTIPLE_SELECT, "3", 4, Set.of(1L, 2L));
        Set<Long> s = selected.isBlank() ? Set.of()
                : java.util.Arrays.stream(selected.split(",")).map(Long::valueOf).collect(java.util.stream.Collectors.toSet());
        Grade g = grading.grade(q, s, null);
        assertThat(g.awardedPoints()).isEqualByComparingTo(expected);
        assertThat(g.correct()).isEqualTo(correct);
        assertThat(g.status()).isEqualTo(GradingStatus.AUTO_GRADED);
    }

    @Test
    void multipleSelectWithoutAnswerKeyNeverAwardsPoints() {
        Question q = question(QuestionType.MULTIPLE_SELECT, "3", 3, Set.of());
        assertThat(grading.grade(q, Set.of(1L), null).awardedPoints()).isEqualByComparingTo("0");
    }

    @Test
    void shortAnswerMatchesNormalisedAcceptedAnswers() {
        Question q = question(QuestionType.SHORT_ANSWER, "1", 2, Set.of(1L, 2L), "dynamic dispatch", "late binding");
        assertThat(grading.grade(q, null, "  Dynamic   DISPATCH. ").correct()).isTrue();
        assertThat(grading.grade(q, null, "late binding!").awardedPoints()).isEqualByComparingTo("1");
    }

    @Test
    void unmatchedShortAnswerGoesToManualReview() {
        Question q = question(QuestionType.SHORT_ANSWER, "1", 1, Set.of(1L), "dynamic dispatch");
        Grade g = grading.grade(q, null, "runtime polymorphism");
        assertThat(g.status()).isEqualTo(GradingStatus.PENDING_REVIEW);
        assertThat(g.correct()).isNull();
        assertThat(g.awardedPoints()).isEqualByComparingTo("0");
    }

    @Test
    void blankShortAnswerIsWrongWithoutReview() {
        Question q = question(QuestionType.SHORT_ANSWER, "1", 1, Set.of(1L), "dispatch");
        Grade g = grading.grade(q, null, "   ");
        assertThat(g.status()).isEqualTo(GradingStatus.AUTO_GRADED);
        assertThat(g.correct()).isFalse();
    }

    @Test
    void percentIsRoundedHalfUp() {
        assertThat(GradingService.percent(new BigDecimal("1"), new BigDecimal("3"))).isEqualByComparingTo("33.33");
        assertThat(GradingService.percent(new BigDecimal("2"), new BigDecimal("3"))).isEqualByComparingTo("66.67");
        assertThat(GradingService.percent(BigDecimal.ONE, BigDecimal.ZERO)).isEqualByComparingTo("0");
    }
}
