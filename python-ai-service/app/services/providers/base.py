"""Provider abstraction: the rest of the service never knows which LLM answers."""
from abc import ABC, abstractmethod
from typing import Any


class LLMError(Exception):
    """The provider failed (network, HTTP error, refusal). Mapped to 502 llm_error."""


class LLMTimeoutError(LLMError):
    """The provider did not answer in time. Mapped to 504 llm_timeout."""


class LLMProvider(ABC):
    name: str
    model: str

    @abstractmethod
    async def complete(
        self,
        system: str,
        user: str,
        *,
        temperature: float,
        max_tokens: int,
        task: dict[str, Any] | None = None,
    ) -> str:
        """Return the raw text answer of the model.

        ``task`` is the structured request behind the prompt. Real providers ignore it;
        the deterministic MockProvider uses it to build a valid answer without any network call.
        """
