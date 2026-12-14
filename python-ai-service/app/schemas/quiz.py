"""Wire contract with Spring (snake_case). Mirrors com.edusmart.ai.AiPayloads."""
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field

QuestionType = Literal["SINGLE_CHOICE", "MULTIPLE_SELECT", "TRUE_FALSE", "SHORT_ANSWER"]
Difficulty = Literal["EASY", "MEDIUM", "HARD"]


class Objective(BaseModel):
    code: str = Field(min_length=1, max_length=40)
    title: str = Field(min_length=1, max_length=300)


class GenerateQuizRequest(BaseModel):
    course_title: str = Field(min_length=1, max_length=200)
    lesson_title: str | None = Field(default=None, max_length=200)
    topic: str | None = Field(default=None, max_length=300)
    difficulty: Difficulty = "MEDIUM"
    question_count: int = Field(ge=1, le=20)
    question_types: list[QuestionType] = Field(min_length=1)
    objectives: list[Objective] = Field(default_factory=list)
    material: str = Field(default="", max_length=200_000)
    avoid_statements: list[str] = Field(default_factory=list)
    language: str = Field(default="en", max_length=10)


class GeneratedOption(BaseModel):
    # Extra keys invented by the model are dropped, never forwarded.
    model_config = ConfigDict(extra="ignore")
    text: str = Field(min_length=1, max_length=500)
    correct: bool


class GeneratedQuestion(BaseModel):
    model_config = ConfigDict(extra="ignore")
    type: QuestionType
    statement: str = Field(min_length=5, max_length=2000)
    difficulty: Difficulty = "MEDIUM"
    options: list[GeneratedOption] = Field(default_factory=list)
    accepted_answers: list[str] = Field(default_factory=list)
    explanation: str = Field(min_length=5, max_length=2000)
    objective_code: str | None = None


class GeneratedQuiz(BaseModel):
    model_config = ConfigDict(extra="ignore")
    questions: list[GeneratedQuestion] = Field(min_length=1)


class GeneratedQuizResponse(GeneratedQuiz):
    provider: str
    model: str
    attempts: int


class ValidateQuizRequest(BaseModel):
    """Body of /api/ai/validate-quiz: a quiz plus the constraints it must meet."""
    quiz: GeneratedQuiz
    question_types: list[QuestionType] = Field(default_factory=lambda: ["SINGLE_CHOICE", "MULTIPLE_SELECT", "TRUE_FALSE", "SHORT_ANSWER"])
    objective_codes: list[str] = Field(default_factory=list)
    expected_count: int | None = Field(default=None, ge=1, le=20)
    avoid_statements: list[str] = Field(default_factory=list)


class ValidateQuizResponse(BaseModel):
    valid: bool
    errors: list[str]
