from app.core.config import Settings
from app.prompts import performance as prompts
from app.schemas.performance import (ExplainPerformanceRequest, PerformanceExplanation,
                                     PerformanceExplanationResponse)
from app.services._pipeline import run_with_retries
from app.services.providers.base import LLMProvider

EXPLANATION_TEMPERATURE = 0.3


def _rules(e: PerformanceExplanation) -> list[str]:
    errors = []
    if not e.study_tips:
        errors.append("study_tips must contain at least one tip")
    if any(not s.strip() for s in e.strengths + e.focus_areas + e.study_tips):
        errors.append("list items must not be empty")
    return errors


async def explain_performance(req: ExplainPerformanceRequest, provider: LLMProvider,
                              settings: Settings) -> PerformanceExplanationResponse:
    explanation, _ = await run_with_retries(
        operation="explain_performance", provider=provider, settings=settings,
        system=prompts.SYSTEM_PROMPT, user=prompts.build_user_prompt(req),
        temperature=EXPLANATION_TEMPERATURE,
        task={"kind": "performance", "request": req.model_dump()},
        schema=PerformanceExplanation, rules=_rules, correction=prompts.build_correction,
    )
    return PerformanceExplanationResponse(**explanation.model_dump(), provider=provider.name, model=provider.model)
