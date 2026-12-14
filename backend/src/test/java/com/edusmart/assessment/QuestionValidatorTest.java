package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.OptionInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionValidatorTest {
    private final QuestionValidator validator = new QuestionValidator();

    private static OptionInput ok(String t) { return new OptionInput(t, true); }
    private static OptionInput ko(String t) { return new OptionInput(t, false); }

    @Test
    void validSingleChoice() {
        assertThat(validator.validate(QuestionType.SINGLE_CHOICE, "Q?", List.of(ok("A"), ko("B"), ko("C")))).isEmpty();
    }

    @Test
    void singleChoiceNeedsExactlyOneCorrect() {
        assertThat(validator.validate(QuestionType.SINGLE_CHOICE, "Q?", List.of(ok("A"), ok("B"))))
                .contains("A single-choice question needs exactly one correct option");
        assertThat(validator.validate(QuestionType.SINGLE_CHOICE, "Q?", List.of(ko("A"), ko("B"))))
                .contains("A single-choice question needs exactly one correct option");
    }

    @Test
    void multipleSelectNeedsACorrectOption() {
        assertThat(validator.validate(QuestionType.MULTIPLE_SELECT, "Q?", List.of(ko("A"), ko("B"))))
                .contains("A multiple-select question needs at least one correct option");
        assertThat(validator.validate(QuestionType.MULTIPLE_SELECT, "Q?", List.of(ok("A"), ok("B"), ko("C")))).isEmpty();
    }

    @Test
    void trueFalseNeedsExactlyTrueAndFalse() {
        assertThat(validator.validate(QuestionType.TRUE_FALSE, "Q?", List.of(ok("True"), ko("False")))).isEmpty();
        assertThat(validator.validate(QuestionType.TRUE_FALSE, "Q?", List.of(ok("Yes"), ko("No"))))
                .contains("A true/false question needs exactly the options True and False");
    }

    @Test
    void shortAnswerAcceptsUpToTenAnswers() {
        assertThat(validator.validate(QuestionType.SHORT_ANSWER, "Q?", List.of(ok("dispatch")))).isEmpty();
        List<OptionInput> eleven = java.util.stream.IntStream.range(0, 11).mapToObj(i -> ok("a" + i)).toList();
        assertThat(validator.validate(QuestionType.SHORT_ANSWER, "Q?", eleven)).hasSize(1);
    }

    @Test
    void commonRules() {
        assertThat(validator.validate(null, "Q?", List.of())).containsExactly("Question type is required");
        assertThat(validator.validate(QuestionType.SINGLE_CHOICE, " ", List.of(ok("A"), ko("a "))))
                .contains("Statement is required", "Options must be distinct");
        assertThat(validator.validate(QuestionType.SINGLE_CHOICE, "Q?", List.of(ok("A"), ko(""))))
                .contains("Options cannot be empty");
    }
}
