"""Deterministic provider: no network, no key. Same input -> same output.

It builds its answer from the structured task (lesson material, objectives, requested
types) and returns it as JSON text, so the whole pipeline (extraction, schema, rules) runs.
It never invents student data: explanations only restate the aggregated numbers received.
"""
import json
import re
from typing import Any

from app.services.providers.base import LLMProvider
from app.validators.quiz_rules import similar

_SENTENCE = re.compile(r"(?<=[.!?])\s+")
_WORD = re.compile(r"[A-Za-z][A-Za-z\-]{5,}")


class MockProvider(LLMProvider):
    name = "mock"

    def __init__(self, model: str = ""):
        self.model = model or "mock-1"

    async def complete(self, system, user, *, temperature, max_tokens, task=None) -> str:
        task = task or {}
        if task.get("kind") == "quiz":
            return json.dumps(_quiz(task["request"]))
        if task.get("kind") == "performance":
            return json.dumps(_performance(task["request"]))
        return json.dumps({"error": "unknown task"})


# ---------- quiz ----------

def _facts(req: dict) -> list[str]:
    text = re.sub(r"[#*`>_]", " ", req.get("material") or "")
    text = re.sub(r"\s+", " ", text)
    facts = [s.strip() for s in _SENTENCE.split(text) if 30 <= len(s.strip()) <= 220]
    topic = req.get("topic") or req.get("lesson_title") or req["course_title"]
    facts += [f"{o['title']} is a learning objective of this lesson" for o in req.get("objectives") or []]
    lesson = req.get("lesson_title") or topic
    facts += [  # generic statements, used only when the material is too short
        f"{topic} is covered in the course {req['course_title']}",
        f"The lesson {lesson} belongs to the course {req['course_title']}",
        f"Practising {topic} with small exercises reinforces understanding",
        f"Reviewing the explanations of missed questions about {topic} improves mastery",
    ]
    return facts


def _key_word(sentence: str) -> str | None:
    words = sorted(set(_WORD.findall(sentence)), key=lambda w: (-len(w), w))
    return words[0] if words else None


def _question(qtype: str, fact: str, others: list[str], req: dict, objective: str | None) -> dict | None:
    lesson = req.get("lesson_title") or req.get("topic") or req["course_title"]
    base = {"type": qtype, "difficulty": req.get("difficulty", "MEDIUM"), "objective_code": objective,
            "accepted_answers": [], "options": []}
    if qtype == "TRUE_FALSE":
        return base | {
            "statement": f"True or false: {fact}",
            "options": [{"text": "True", "correct": True}, {"text": "False", "correct": False}],
            "explanation": f"The lesson \"{lesson}\" states it explicitly: {fact}",
        }
    if qtype == "SHORT_ANSWER":
        word = _key_word(fact)
        if not word:
            return None
        blanked = fact.replace(word, "_____", 1)
        return base | {
            "statement": f"Fill in the missing term: {blanked}",
            "accepted_answers": [word],
            "explanation": f"The complete sentence in the lesson is: {fact}",
        }
    distractors = [
        f"The lesson \"{lesson}\" says the opposite of: {fact[:80]}",
        f"This idea is never mentioned in \"{lesson}\"",
        f"It only applies outside {req['course_title']}",
        "It is a deprecated practice that should be avoided",
    ]
    if qtype == "SINGLE_CHOICE":
        return base | {
            "statement": f"Which statement is supported by the lesson \"{lesson}\" about: {fact[:70]}?",
            "options": [{"text": fact, "correct": True}] + [{"text": d, "correct": False} for d in distractors[:3]],
            "explanation": f"Only the first option is stated in the lesson: {fact}",
        }
    if qtype == "MULTIPLE_SELECT":
        second = next((o for o in others if o != fact), None)
        if not second:
            return None
        return base | {
            "statement": f"Select every statement supported by the lesson \"{lesson}\" (starting with: {fact[:60]})",
            "options": [{"text": fact, "correct": True}, {"text": second, "correct": True}]
                       + [{"text": d, "correct": False} for d in distractors[:2]],
            "explanation": f"The lesson states both: \"{fact}\" and \"{second}\".",
        }
    return None


def _quiz(req: dict) -> dict:
    facts = _facts(req)
    types = req["question_types"]
    codes = [o["code"] for o in req.get("objectives") or []]
    taken: list[str] = list(req.get("avoid_statements") or [])
    questions: list[dict] = []
    i = 0
    for fact in facts * 2:
        if len(questions) >= req["question_count"]:
            break
        for shift in range(len(types)):
            qtype = types[(i + shift) % len(types)]
            objective = codes[len(questions) % len(codes)] if codes else None
            q = _question(qtype, fact, facts, req, objective)
            if q and not any(similar(q["statement"], s) for s in taken):
                questions.append(q)
                taken.append(q["statement"])
                i += 1
                break
    return {"questions": questions}


# ---------- performance ----------

def _performance(req: dict) -> dict:
    objectives = req.get("objectives") or []
    assessed = [o for o in objectives if o.get("mastery") is not None]
    strong = [o for o in assessed if o.get("level") == "PROFICIENT"]
    weak = sorted((o for o in assessed if o.get("level") != "PROFICIENT"), key=lambda o: o["mastery"])
    avg = req.get("overall_average")
    done, total = req.get("completed_lessons", 0), req.get("total_lessons", 0)

    summary = f"In {req['course_title']} you have completed {done} of {total} lessons"
    summary += f" with an average quiz score of {avg:.0f}%." if avg is not None else " and have no graded quiz yet."
    if weak:
        summary += f" Your weakest objective is \"{weak[0]['title']}\" ({weak[0]['mastery'] * 100:.0f}% mastery)."
    elif strong:
        summary += " Every assessed objective is at the proficient level."
    return {
        "summary": summary,
        "strengths": [f"{o['title']} ({o['mastery'] * 100:.0f}% mastery)" for o in strong][:4],
        "focus_areas": [f"{o['title']} ({o['mastery'] * 100:.0f}% mastery, {o.get('level', 'WEAK').lower()})"
                        for o in weak][:4],
        "study_tips": ([f"Review the lessons linked to \"{weak[0]['title']}\", then retry the quiz."] if weak else [])
                      + (["Finish the remaining lessons before the final assessment."] if done < total else [])
                      + ["Read the explanation of every missed question after each attempt."],
    }
