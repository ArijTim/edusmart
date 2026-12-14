from app.core.config import Settings
from app.prompts import quiz_generation as prompts
from app.schemas.quiz import GeneratedQuiz, GeneratedQuizResponse, GenerateQuizRequest
from app.services._pipeline import run_with_retries
from app.services.providers.base import LLMProvider
from app.validators.quiz_rules import validate_quiz

QUIZ_TEMPERATURE = 0.4


async def generate_quiz(req: GenerateQuizRequest, provider: LLMProvider, settings: Settings) -> GeneratedQuizResponse:
    material = prompts.truncate_material(req.material, settings.ai_max_context_chars)
    codes = [o.code for o in req.objectives]

    def rules(quiz: GeneratedQuiz) -> list[str]:
        return validate_quiz(quiz, allowed_types=list(req.question_types), objective_codes=codes,
                             expected_count=req.question_count, avoid_statements=req.avoid_statements)

    quiz, attempts = await run_with_retries(
        operation="generate_quiz", provider=provider, settings=settings,
        system=prompts.SYSTEM_PROMPT, user=prompts.build_user_prompt(req, material),
        temperature=QUIZ_TEMPERATURE,
        task={"kind": "quiz", "request": req.model_dump() | {"material": material}},
        schema=GeneratedQuiz, rules=rules, correction=prompts.build_correction,
    )
    return GeneratedQuizResponse(questions=quiz.questions, provider=provider.name, model=provider.model,
                                 attempts=attempts)
