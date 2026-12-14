"""Claude through the official Anthropic SDK (async client)."""
from typing import Any

import anthropic

from app.services.providers.base import LLMError, LLMProvider, LLMTimeoutError

DEFAULT_MODEL = "claude-opus-5-5"
FALLBACK_BETA = "server-side-fallback-2026-07-01"


class AnthropicProvider(LLMProvider):
    name = "anthropic"

    def __init__(self, *, model: str, api_key: str | None, timeout: float, fallbacks: str = "default"):
        self.model = model or DEFAULT_MODEL
        self._fallbacks = fallbacks.strip()
        kwargs: dict[str, Any] = {"timeout": timeout, "max_retries": 1}
        if api_key:
            kwargs["api_key"] = api_key  # otherwise the SDK resolves ANTHROPIC_API_KEY / ant auth profile
        self._client = anthropic.AsyncAnthropic(**kwargs)

    async def complete(self, system, user, *, temperature, max_tokens, task=None) -> str:
        # Current Claude models reject sampling parameters: `temperature` is not sent;
        # the depth/cost trade-off is controlled by `effort` instead.
        request: dict[str, Any] = {
            "model": self.model,
            "max_tokens": max_tokens,
            "system": system,
            "messages": [{"role": "user", "content": user}],
            "output_config": {"effort": "medium"},
        }
        try:
            if self._fallbacks:
                response = await self._client.beta.messages.create(
                    betas=[FALLBACK_BETA], fallbacks=self._fallbacks, **request
                )
            else:
                response = await self._client.messages.create(**request)
        except anthropic.APITimeoutError as e:
            raise LLMTimeoutError("Anthropic request timed out") from e
        except anthropic.APIStatusError as e:
            raise LLMError(f"Anthropic API error (HTTP {e.status_code})") from e
        except anthropic.APIConnectionError as e:
            raise LLMError("Cannot reach the Anthropic API") from e

        if response.stop_reason == "refusal":
            raise LLMError("The model declined the request")
        text = "".join(block.text for block in response.content if block.type == "text")
        if not text.strip():
            raise LLMError("The model returned no text")
        return text
