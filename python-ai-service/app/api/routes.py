from fastapi import APIRouter, Depends

from app.api.deps import verify_internal_token
from app.core.config import Settings, get_settings
from app.schemas.performance import ExplainPerformanceRequest, PerformanceExplanationResponse
from app.schemas.quiz import (GeneratedQuizResponse, GenerateQuizRequest, ValidateQuizRequest,
                              ValidateQuizResponse)
from app.services.performance_explainer import explain_performance
from app.services.providers import LLMProvider, get_provider
from app.services.quiz_generator import generate_quiz
from app.validators.quiz_rules import validate_quiz

router = APIRouter(prefix="/api/ai", dependencies=[Depends(verify_internal_token)])


@router.post("/generate-quiz", response_model=GeneratedQuizResponse)
async def generate_quiz_endpoint(req: GenerateQuizRequest, provider: LLMProvider = Depends(get_provider),
                                 settings: Settings = Depends(get_settings)) -> GeneratedQuizResponse:
    return await generate_quiz(req, provider, settings)


@router.post("/validate-quiz", response_model=ValidateQuizResponse)
async def validate_quiz_endpoint(req: ValidateQuizRequest) -> ValidateQuizResponse:
    errors = validate_quiz(req.quiz, allowed_types=list(req.question_types), objective_codes=req.objective_codes,
                           expected_count=req.expected_count, avoid_statements=req.avoid_statements)
    return ValidateQuizResponse(valid=not errors, errors=errors)


@router.post("/explain-performance", response_model=PerformanceExplanationResponse)
async def explain_performance_endpoint(req: ExplainPerformanceRequest, provider: LLMProvider = Depends(get_provider),
                                       settings: Settings = Depends(get_settings)) -> PerformanceExplanationResponse:
    return await explain_performance(req, provider, settings)
