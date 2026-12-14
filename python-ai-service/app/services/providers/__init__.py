from functools import lru_cache

from app.core.config import Settings, get_settings
from app.services.providers.base import LLMError, LLMProvider, LLMTimeoutError
from app.services.providers.mock import MockProvider

__all__ = ["LLMError", "LLMProvider", "LLMTimeoutError", "MockProvider", "build_provider", "get_provider"]


def build_provider(settings: Settings) -> LLMProvider:
    if settings.ai_provider == "anthropic":
        from app.services.providers.anthropic_provider import AnthropicProvider
        return AnthropicProvider(model=settings.ai_model, api_key=settings.anthropic_api_key,
                                 timeout=settings.ai_request_timeout_seconds, fallbacks=settings.anthropic_fallbacks)
    if settings.ai_provider == "openai_compatible":
        from app.services.providers.openai_compatible import OpenAICompatibleProvider
        return OpenAICompatibleProvider(base_url=settings.openai_base_url, api_key=settings.openai_api_key,
                                        model=settings.ai_model, timeout=settings.ai_request_timeout_seconds)
    return MockProvider(settings.ai_model)


@lru_cache
def get_provider() -> LLMProvider:
    return build_provider(get_settings())
