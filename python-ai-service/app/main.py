"""EduSmart AI service: LLM calls, prompt construction and output validation.

It never stores anything, never publishes a quiz and only receives anonymous aggregates
about students. Spring stays the authority for every business decision.
"""
import logging
import time

from fastapi import Depends, FastAPI, Request
from fastapi.responses import JSONResponse

from app.api.deps import UnauthorizedError
from app.api.routes import router
from app.core.config import get_settings
from app.core.logging import configure_logging
from app.services.errors import InvalidLLMOutputError
from app.services.providers import LLMProvider, LLMTimeoutError, get_provider
from app.services.providers.base import LLMError

settings = get_settings()
configure_logging(settings.log_level)
log = logging.getLogger("edusmart.ai")

app = FastAPI(title="EduSmart AI Service", version="1.0.0")
app.include_router(router)


@app.middleware("http")
async def access_log(request: Request, call_next):
    started = time.perf_counter()
    response = await call_next(request)
    log.info("%s %s -> %d (%d ms)", request.method, request.url.path, response.status_code,
             (time.perf_counter() - started) * 1000)
    return response


@app.exception_handler(UnauthorizedError)
async def unauthorized(_: Request, __: UnauthorizedError):
    return JSONResponse(status_code=401, content={"error": "unauthorized"})


@app.exception_handler(LLMTimeoutError)
async def llm_timeout(_: Request, __: LLMTimeoutError):
    return JSONResponse(status_code=504, content={"error": "llm_timeout"})


@app.exception_handler(LLMError)
async def llm_error(_: Request, exc: LLMError):
    log.warning("LLM provider error: %s", exc)
    return JSONResponse(status_code=502, content={"error": "llm_error"})


@app.exception_handler(InvalidLLMOutputError)
async def invalid_output(_: Request, exc: InvalidLLMOutputError):
    return JSONResponse(status_code=422, content={"error": "invalid_llm_output", "details": exc.details})


@app.get("/health")
async def health(provider: LLMProvider = Depends(get_provider)):
    # Provider and model only: never the key.
    return {"status": "UP", "provider": provider.name, "model": provider.model}
