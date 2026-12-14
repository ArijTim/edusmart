"""Service configuration, read from environment variables (never hard-coded secrets)."""
from functools import lru_cache
from typing import Literal

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    ai_provider: Literal["mock", "anthropic", "openai_compatible"] = "mock"
    # Empty = provider default (claude-opus-5-5 for anthropic, "mock-1" for mock).
    ai_model: str = ""
    ai_internal_token: str = "dev-internal-token"
    ai_max_retries: int = Field(default=2, ge=0, le=5)
    ai_request_timeout_seconds: float = Field(default=60.0, gt=0)
    ai_max_context_chars: int = Field(default=12000, ge=500)
    ai_max_output_tokens: int = Field(default=16000, ge=256)

    # Anthropic: the SDK also resolves credentials itself (ANTHROPIC_API_KEY, ANTHROPIC_AUTH_TOKEN, `ant auth login`).
    anthropic_api_key: str | None = None
    # Server-side refusal fallback ("default" = let the API pick); empty string disables it.
    anthropic_fallbacks: str = "default"

    openai_base_url: str = "http://localhost:11434/v1"
    openai_api_key: str | None = None

    log_level: str = "INFO"


@lru_cache
def get_settings() -> Settings:
    return Settings()
