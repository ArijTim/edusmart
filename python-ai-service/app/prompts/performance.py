"""Prompts for the student performance explanation. Input is aggregated and anonymous."""
from app.schemas.performance import ExplainPerformanceRequest

SYSTEM_PROMPT = """You are a supportive learning coach on an online course platform.
You receive aggregated results of one student in one course. Rules:
- Use ONLY the numbers provided. Never invent scores, lessons, objectives or dates.
- Be encouraging and concrete; address the student as "you".
- strengths: objectives at a good level; focus_areas: the weakest objectives first; study_tips: 2 to 4 actionable tips.
- Respond with a single JSON object and nothing else:
{"summary": "2-4 sentences", "strengths": ["string"], "focus_areas": ["string"], "study_tips": ["string"]}"""


def build_user_prompt(req: ExplainPerformanceRequest) -> str:
    def pct(v):
        return "n/a" if v is None else f"{v:.0f}%"

    objectives = "\n".join(
        f"- {o.code} {o.title}: mastery {pct(o.mastery * 100 if o.mastery is not None else None)}, "
        f"level {o.level or 'not assessed'}, last score {pct(o.last_score)}"
        for o in req.objectives) or "(none)"
    scores = "\n".join(
        f"- {s.quiz_title}: {pct(s.score)}"
        + ("" if s.passed is None else (" (passed)" if s.passed else " (not passed)"))
        for s in req.recent_scores) or "(none)"
    return (
        f"Course: {req.course_title}\n"
        f"Lessons completed: {req.completed_lessons} of {req.total_lessons}\n"
        f"Average quiz score: {pct(req.overall_average)}\n"
        f"Learning objectives:\n{objectives}\n"
        f"Recent quiz attempts:\n{scores}"
    )


def build_correction(errors: list[str]) -> str:
    return ("\n\nYour previous answer was invalid:\n" + "\n".join(f"- {e}" for e in errors[:10]) +
            "\nReturn a corrected JSON object.")
