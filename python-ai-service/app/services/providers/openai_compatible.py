"""Any server exposing the OpenAI Chat Completions API (Ollama, LM Studio, vLLM, hosted services)."""
import httpx

from app.services.providers.base import LLMError, LLMProvider, LLMTimeoutError


class OpenAICompatibleProvider(LLMProvider):
    name = "openai_compatible"

    def __init__(self, *, base_url: str, api_key: str | None, model: str, timeout: float,
                 transport: httpx.AsyncBaseTransport | None = None):
        if not model:
            raise ValueError("AI_MODEL is required for AI_PROVIDER=openai_compatible")
        self.model = model
        self._url = base_url.rstrip("/") + "/chat/completions"
        self._headers = {"Authorization": f"Bearer {api_key}"} if api_key else {}
        self._timeout = timeout
        self._transport = transport

    async def complete(self, system, user, *, temperature, max_tokens, task=None) -> str:
        body = {
            "model": self.model,
            "temperature": temperature,
            "max_tokens": max_tokens,
            "messages": [{"role": "system", "content": system}, {"role": "user", "content": user}],
        }
        try:
            async with httpx.AsyncClient(timeout=self._timeout, transport=self._transport) as client:
                response = await client.post(self._url, json=body, headers=self._headers)
        except httpx.TimeoutException as e:
            raise LLMTimeoutError("LLM request timed out") from e
        except httpx.HTTPError as e:
            raise LLMError("Cannot reach the LLM server") from e
        if response.status_code >= 400:
            raise LLMError(f"LLM server error (HTTP {response.status_code})")
        try:
            content = response.json()["choices"][0]["message"]["content"]
        except (ValueError, KeyError, IndexError, TypeError) as e:
            raise LLMError("Unexpected response shape from the LLM server") from e
        if not isinstance(content, str) or not content.strip():
            raise LLMError("The model returned no text")
        return content
