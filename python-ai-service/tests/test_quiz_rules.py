from app.schemas.quiz import GeneratedQuiz
from app.validators.json_extract import JsonExtractionError, extract_json_object
from app.validators.quiz_rules import similar, validate_quiz
from tests.conftest import single_choice, true_false

import pytest

ALL = ["SINGLE_CHOICE", "MULTIPLE_SELECT", "TRUE_FALSE", "SHORT_ANSWER"]


def quiz(*questions) -> GeneratedQuiz:
    return GeneratedQuiz.model_validate({"questions": list(questions)})


def test_valid_quiz_has_no_errors():
    q = quiz(single_choice("Which implementation runs at runtime?"), true_false("Dynamic dispatch is resolved at runtime."))
    assert validate_quiz(q, allowed_types=ALL, objective_codes=["OOP-3"], expected_count=2) == []


def test_single_choice_needs_exactly_one_correct():
    bad = single_choice("Which implementation runs at runtime?")
    bad["options"][1]["correct"] = True
    errors = validate_quiz(quiz(bad), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any("exactly one correct" in e for e in errors)


def test_multiple_select_needs_two_correct_and_not_all():
    q = {"type": "MULTIPLE_SELECT", "statement": "Select the OOP pillars.", "explanation": "Definitions.",
         "objective_code": "OOP-3",
         "options": [{"text": "Encapsulation", "correct": True}, {"text": "Compilation", "correct": False},
                     {"text": "Linking", "correct": False}]}
    errors = validate_quiz(quiz(q), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any("at least two correct" in e for e in errors)
    for o in q["options"]:
        o["correct"] = True
    errors = validate_quiz(quiz(q), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any("every option correct" in e for e in errors)


def test_true_false_options_are_fixed():
    q = true_false("Java supports dynamic dispatch.")
    q["options"][0]["text"] = "Yes"
    errors = validate_quiz(quiz(q), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any('"True" and "False"' in e for e in errors)


def test_short_answer_rules():
    q = {"type": "SHORT_ANSWER", "statement": "Name the dispatch mechanism.", "explanation": "From the lesson.",
         "objective_code": "OOP-3", "accepted_answers": [],
         "options": [{"text": "x", "correct": True}]}
    errors = validate_quiz(quiz(q), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any("must not have options" in e for e in errors)
    assert any("accepted answers" in e for e in errors)


def test_type_count_and_objective_constraints():
    q = quiz(true_false("Dynamic dispatch is resolved at runtime.", code="UNKNOWN-1"))
    errors = validate_quiz(q, allowed_types=["SINGLE_CHOICE"], objective_codes=["OOP-3"], expected_count=2)
    assert any("Expected exactly 2" in e for e in errors)
    assert any("not allowed" in e for e in errors)
    assert any("objective_code must be one of" in e for e in errors)


def test_objective_must_be_null_without_objectives():
    errors = validate_quiz(quiz(true_false("Dynamic dispatch is resolved at runtime.")), allowed_types=ALL,
                           objective_codes=[])
    assert any("must be null" in e for e in errors)


def test_duplicates_and_avoid_statements_are_detected():
    q = quiz(true_false("Dynamic dispatch is resolved at runtime."),
             true_false("Dynamic dispatch is resolved at run time!"))
    errors = validate_quiz(q, allowed_types=ALL, objective_codes=["OOP-3"],
                           avoid_statements=["dynamic dispatch is resolved at runtime"])
    assert any("duplicates an earlier question" in e for e in errors)
    assert any("repeats an existing question" in e for e in errors)


def test_banned_options():
    q = single_choice("Which implementation runs at runtime?")
    q["options"][3]["text"] = "All of the above"
    errors = validate_quiz(quiz(q), allowed_types=ALL, objective_codes=["OOP-3"])
    assert any("all/none of the above" in e for e in errors)


def test_similarity():
    assert similar("What is polymorphism?", "what is Polymorphism")
    assert not similar("What is polymorphism?", "Define encapsulation in Java.")


@pytest.mark.parametrize("text", [
    '{"questions": []}',
    'Here is the quiz:\n```json\n{"questions": []}\n```\nGood luck!',
    'Sure! {"questions": []} Hope it helps.',
])
def test_json_extraction_tolerates_fences_and_prose(text):
    assert extract_json_object(text) == {"questions": []}


@pytest.mark.parametrize("text", ["", "no json here", "[1, 2, 3]", '{"broken": '])
def test_json_extraction_failures(text):
    with pytest.raises(JsonExtractionError):
        extract_json_object(text)
