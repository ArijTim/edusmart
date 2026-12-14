"""Shared call -> extract -> validate -> retry loop."""
import asyncio
import logging
import time
from collections.abc import Callable
from typing import Any, TypeVar

from pydantic import BaseModel, ValidationError

from app.core.config import Settings
from app.services.errors import InvalidLLMOutputError
from app.services.providers.base import LLMProvider, LLMTimeoutError
from app.validators.json_extract import JsonExtractionError, extract_json_object

log = logging.getLogger("edusmart.ai")
T = TypeVar("T", bound=BaseModel)


def pydantic_errors(e: ValidationError) -> list[str]:
    return [f"{'.'.join(str(p) for p in err['loc']) or 'root'}: {err['msg']}" for err in e.errors()[:20]]


async def run_with_retries(
    *,
    operation: str,
    provider: LLMProvider,
    settings: Settings,
    system: str,
    user: str,
    temperature: float,
    task: dict[str, Any],
    schema: type[T],
    rules: Callable[[T], list[str]],
    correction: Callable[[list[str]], str],
) -> tuple[T, int]:
    started = time.perf_counter()
    errors: list[str] = []
    attempts = 1 + settings.ai_max_retries
    for attempt in range(1, attempts + 1):
        prompt = user + correction(errors) if errors else user
        try:
            text = await asyncio.wait_for(
                provider.complete(system, prompt, temperature=temperature,
                                  max_tokens=settings.ai_max_output_tokens, task=task),
                timeout=settings.ai_request_timeout_seconds,
            )
        except asyncio.TimeoutError as e:
            _log(operation, provider, attempt, started, "timeout")
            raise LLMTimeoutError("LLM call timed out") from e
        try:
            parsed = schema.model_validate(extract_json_object(text))
            errors = rules(parsed)
        except JsonExtractionError as e:
            errors = [str(e)]
        except ValidationError as e:
            errors = pydantic_errors(e)
        if not errors:
            _log(operation, provider, attempt, started, "ok")
            return parsed, attempt
        log.info("operation=%s attempt=%d invalid_output errors=%d", operation, attempt, len(errors))
    _log(operation, provider, attempts, started, "invalid_output")
    raise InvalidLLMOutputError(errors)


def _log(operation: str, provider: LLMProvider, attempts: int, started: float, outcome: str) -> None:
    # Never log prompts, material or keys: only metadata.
    log.info("operation=%s provider=%s model=%s attempts=%d duration_ms=%d outcome=%s",
             operation, provider.name, provider.model, attempts,
             (time.perf_counter() - started) * 1000, outcome)
