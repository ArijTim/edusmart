"""Aggregated, anonymous performance data (no name, e-mail or identifier)."""
from pydantic import BaseModel, ConfigDict, Field


class ObjectivePerformance(BaseModel):
    code: str
    title: str
    mastery: float | None = Field(default=None, ge=0, le=1)
    level: str | None = None
    last_score: float | None = Field(default=None, ge=0, le=100)


class QuizScore(BaseModel):
    quiz_title: str
    score: float | None = Field(default=None, ge=0, le=100)
    passed: bool | None = None


class ExplainPerformanceRequest(BaseModel):
    course_title: str = Field(min_length=1, max_length=200)
    overall_average: float | None = Field(default=None, ge=0, le=100)
    completed_lessons: int = Field(ge=0)
    total_lessons: int = Field(ge=0)
    objectives: list[ObjectivePerformance] = Field(default_factory=list)
    recent_scores: list[QuizScore] = Field(default_factory=list)


class PerformanceExplanation(BaseModel):
    model_config = ConfigDict(extra="ignore")
    summary: str = Field(min_length=10, max_length=2000)
    strengths: list[str] = Field(default_factory=list, max_length=6)
    focus_areas: list[str] = Field(default_factory=list, max_length=6)
    study_tips: list[str] = Field(default_factory=list, max_length=6)


class PerformanceExplanationResponse(PerformanceExplanation):
    provider: str
    model: str
