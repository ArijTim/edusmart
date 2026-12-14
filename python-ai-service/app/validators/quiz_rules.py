"""Semantic rules a generated quiz must satisfy, on top of the Pydantic schema.

Spring re-validates with QuestionValidator: this layer exists so the model can be asked to
correct itself (retry with the error list) before anything reaches the backend.
"""
import re
from difflib import SequenceMatcher

from app.schemas.quiz import GeneratedQuestion, GeneratedQuiz

DUPLICATE_THRESHOLD = 0.85
_BANNED_OPTIONS = {"all of the above", "none of the above"}


def normalise(text: str) -> str:
    text = re.sub(r"[^\w\s]", " ", text.lower())
    return re.sub(r"\s+", " ", text).strip()


def similar(a: str, b: str) -> bool:
    na, nb = normalise(a), normalise(b)
    if not na or not nb:
        return False
    return na == nb or SequenceMatcher(None, na, nb).ratio() >= DUPLICATE_THRESHOLD


def validate_question(q: GeneratedQuestion, prefix: str) -> list[str]:
    errors: list[str] = []
    texts = [normalise(o.text) for o in q.options]
    correct = sum(1 for o in q.options if o.correct)

    if q.type == "SINGLE_CHOICE":
        if not 3 <= len(q.options) <= 6:
            errors.append(f"{prefix}: SINGLE_CHOICE needs 3 to 6 options (got {len(q.options)})")
        if correct != 1:
            errors.append(f"{prefix}: SINGLE_CHOICE needs exactly one correct option (got {correct})")
    elif q.type == "MULTIPLE_SELECT":
        if not 3 <= len(q.options) <= 6:
            errors.append(f"{prefix}: MULTIPLE_SELECT needs 3 to 6 options (got {len(q.options)})")
        if correct < 2:
            errors.append(f"{prefix}: MULTIPLE_SELECT needs at least two correct options (got {correct})")
        if q.options and correct == len(q.options):
            errors.append(f"{prefix}: MULTIPLE_SELECT cannot have every option correct")
    elif q.type == "TRUE_FALSE":
        if sorted(texts) != ["false", "true"]:
            errors.append(f"{prefix}: TRUE_FALSE options must be exactly \"True\" and \"False\"")
        if correct != 1:
            errors.append(f"{prefix}: TRUE_FALSE needs exactly one correct option (got {correct})")
    elif q.type == "SHORT_ANSWER":
        if q.options:
            errors.append(f"{prefix}: SHORT_ANSWER must not have options")
        answers = [a for a in q.accepted_answers if a.strip()]
        if not 1 <= len(answers) <= 5:
            errors.append(f"{prefix}: SHORT_ANSWER needs 1 to 5 accepted answers (got {len(answers)})")
        if any(len(a) > 100 for a in answers):
            errors.append(f"{prefix}: SHORT_ANSWER accepted answers must be short (max 100 characters)")

    if q.type != "SHORT_ANSWER" and q.accepted_answers:
        errors.append(f"{prefix}: accepted_answers is only allowed for SHORT_ANSWER")
    if len(set(texts)) != len(texts):
        errors.append(f"{prefix}: options must be distinct")
    if any(t in _BANNED_OPTIONS for t in texts):
        errors.append(f"{prefix}: \"all/none of the above\" options are not allowed")
    return errors


def validate_quiz(
    quiz: GeneratedQuiz,
    *,
    allowed_types: list[str],
    objective_codes: list[str],
    expected_count: int | None = None,
    avoid_statements: list[str] | None = None,
) -> list[str]:
    errors: list[str] = []
    if expected_count is not None and len(quiz.questions) != expected_count:
        errors.append(f"Expected exactly {expected_count} questions, got {len(quiz.questions)}")
    allowed_codes = set(objective_codes)
    avoid = avoid_statements or []

    for i, q in enumerate(quiz.questions, start=1):
        prefix = f"Question {i}"
        if q.type not in allowed_types:
            errors.append(f"{prefix}: type {q.type} is not allowed (allowed: {', '.join(allowed_types)})")
        errors.extend(validate_question(q, prefix))
        if allowed_codes:
            if q.objective_code not in allowed_codes:
                errors.append(f"{prefix}: objective_code must be one of {sorted(allowed_codes)} (got {q.objective_code!r})")
        elif q.objective_code:
            errors.append(f"{prefix}: objective_code must be null because no objective was provided")
        for other in quiz.questions[: i - 1]:
            if similar(q.statement, other.statement):
                errors.append(f"{prefix}: duplicates an earlier question")
                break
        if any(similar(q.statement, s) for s in avoid):
            errors.append(f"{prefix}: repeats an existing question of the quiz")
    return errors
