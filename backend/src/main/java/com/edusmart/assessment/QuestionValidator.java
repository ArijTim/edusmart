package com.edusmart.assessment;

import com.edusmart.assessment.AssessmentDtos.OptionInput;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Structural rules of a question, shared by manual authoring and AI-generated content.
 * Returns human-readable errors (empty list = valid).
 */
@Component
public class QuestionValidator {

    public List<String> validate(QuestionType type, String statement, List<OptionInput> options) {
        List<String> errors = new ArrayList<>();
        if (type == null) {
            return List.of("Question type is required");
        }
        if (statement == null || statement.isBlank()) {
            errors.add("Statement is required");
        }
        List<OptionInput> opts = options == null ? List.of() : options;
        long correct = opts.stream().filter(OptionInput::correct).count();
        if (opts.stream().anyMatch(o -> o.text() == null || o.text().isBlank())) {
            errors.add("Options cannot be empty");
        }
        Set<String> distinct = new HashSet<>();
        for (OptionInput o : opts) {
            if (o.text() != null && !distinct.add(o.text().trim().toLowerCase())) {
                errors.add("Options must be distinct");
                break;
            }
        }
        switch (type) {
            case SINGLE_CHOICE -> {
                if (opts.size() < 2 || opts.size() > 8) errors.add("A single-choice question needs 2 to 8 options");
                if (correct != 1) errors.add("A single-choice question needs exactly one correct option");
            }
            case MULTIPLE_SELECT -> {
                if (opts.size() < 2 || opts.size() > 8) errors.add("A multiple-select question needs 2 to 8 options");
                if (correct < 1) errors.add("A multiple-select question needs at least one correct option");
            }
            case TRUE_FALSE -> {
                Set<String> texts = new HashSet<>();
                opts.forEach(o -> texts.add(o.text() == null ? "" : o.text().trim().toLowerCase()));
                if (opts.size() != 2 || !texts.equals(Set.of("true", "false"))) {
                    errors.add("A true/false question needs exactly the options True and False");
                }
                if (correct != 1) errors.add("A true/false question needs exactly one correct option");
            }
            case SHORT_ANSWER -> {
                if (opts.size() > 10) errors.add("A short-answer question accepts at most 10 accepted answers");
            }
        }
        return errors;
    }
}
