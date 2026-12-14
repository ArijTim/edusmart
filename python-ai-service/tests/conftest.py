import json
from collections.abc import Iterable

import pytest
from fastapi.testclient import TestClient

from app.core.config import Settings, get_settings
from app.main import app
from app.services.providers import LLMProvider, MockProvider, get_provider

TOKEN = "test-internal-token"


class ScriptedProvider(LLMProvider):
    """Returns predefined answers in order (strings, or exceptions to raise). Records the prompts."""
    name = "scripted"
    model = "scripted-1"

    def __init__(self, answers: Iterable):
        self.answers = list(answers)
        self.prompts: list[str] = []

    async def complete(self, system, user, *, temperature, max_tokens, task=None) -> str:
        self.prompts.append(user)
        answer = self.answers.pop(0)
        if isinstance(answer, BaseException):
            raise answer
        if callable(answer):
            return await answer()
        return answer if isinstance(answer, str) else json.dumps(answer)


@pytest.fixture
def settings() -> Settings:
    return Settings(ai_internal_token=TOKEN, ai_max_retries=2, ai_request_timeout_seconds=2.0, _env_file=None)


@pytest.fixture
def make_client(settings):
    def factory(provider: LLMProvider | None = None) -> TestClient:
        app.dependency_overrides[get_settings] = lambda: settings
        app.dependency_overrides[get_provider] = lambda: provider or MockProvider()
        return TestClient(app, headers={"X-Internal-Token": TOKEN})
    yield factory
    app.dependency_overrides.clear()


MATERIAL = (
    "Polymorphism lets a variable of a parent type refer to objects of different subclasses. "
    "When an overridden method is called, the JVM selects the implementation of the runtime class. "
    "This mechanism is called dynamic dispatch and it makes code easier to extend. "
    "Abstract classes and interfaces define contracts that subclasses must implement. "
    "The override annotation asks the compiler to check that a method really overrides another."
)


@pytest.fixture
def quiz_request() -> dict:
    return {
        "course_title": "Java Fundamentals",
        "lesson_title": "Polymorphism",
        "topic": "method overriding",
        "difficulty": "MEDIUM",
        "question_count": 3,
        "question_types": ["SINGLE_CHOICE", "TRUE_FALSE"],
        "objectives": [{"code": "OOP-3", "title": "Use polymorphism to write extensible code"}],
        "material": MATERIAL,
        "avoid_statements": [],
        "language": "en",
    }


def single_choice(statement: str, code: str = "OOP-3") -> dict:
    return {
        "type": "SINGLE_CHOICE", "statement": statement, "difficulty": "MEDIUM",
        "options": [{"text": "Runtime class", "correct": True}, {"text": "Declared type", "correct": False},
                    {"text": "First declared", "correct": False}, {"text": "Random", "correct": False}],
        "accepted_answers": [], "explanation": "Dynamic dispatch uses the runtime class.", "objective_code": code,
    }


def true_false(statement: str, code: str = "OOP-3") -> dict:
    return {
        "type": "TRUE_FALSE", "statement": statement, "difficulty": "MEDIUM",
        "options": [{"text": "True", "correct": True}, {"text": "False", "correct": False}],
        "accepted_answers": [], "explanation": "The lesson says so explicitly.", "objective_code": code,
    }
