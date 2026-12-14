import json

import httpx
import pytest

from app.core.config import Settings
from app.services.providers import LLMError, LLMTimeoutError, MockProvider, build_provider
from app.services.providers.anthropic_provider import DEFAULT_MODEL, AnthropicProvider
from app.services.providers.openai_compatible import OpenAICompatibleProvider


def test_factory_defaults_to_mock():
    provider = build_provider(Settings(_env_file=None))
    assert isinstance(provider, MockProvider)


def test_factory_builds_anthropic_with_default_model():
    provider = build_provider(Settings(ai_provider="anthropic", anthropic_api_key="test-key", _env_file=None))
    assert isinstance(provider, AnthropicProvider)
    assert provider.model == DEFAULT_MODEL


def test_openai_compatible_requires_a_model():
    with pytest.raises(ValueError):
        build_provider(Settings(ai_provider="openai_compatible", ai_model="", _env_file=None))


async def test_mock_is_deterministic():
    task = {"kind": "quiz", "request": {"course_title": "C", "lesson_title": "L", "topic": "T", "difficulty": "EASY",
                                        "question_count": 2, "question_types": ["TRUE_FALSE"], "objectives": [],
                                        "material": "", "avoid_statements": []}}
    a = await MockProvider().complete("s", "u", temperature=0.4, max_tokens=100, task=task)
    b = await MockProvider().complete("s", "u", temperature=0.4, max_tokens=100, task=task)
    assert a == b and len(json.loads(a)["questions"]) == 2


def _provider(handler) -> OpenAICompatibleProvider:
    return OpenAICompatibleProvider(base_url="http://llm.local/v1", api_key="k", model="llama3.1", timeout=5,
                                    transport=httpx.MockTransport(handler))


async def test_openai_compatible_sends_chat_completion_and_reads_content():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        seen["url"] = str(request.url)
        seen["auth"] = request.headers.get("authorization")
        seen["body"] = json.loads(request.content)
        return httpx.Response(200, json={"choices": [{"message": {"content": '{"ok": true}'}}]})

    text = await _provider(handler).complete("sys", "usr", temperature=0.4, max_tokens=50)
    assert text == '{"ok": true}'
    assert seen["url"] == "http://llm.local/v1/chat/completions"
    assert seen["auth"] == "Bearer k"
    assert seen["body"]["temperature"] == 0.4
    assert seen["body"]["messages"][0] == {"role": "system", "content": "sys"}


async def test_openai_compatible_maps_http_errors():
    with pytest.raises(LLMError):
        await _provider(lambda r: httpx.Response(500, json={})).complete("s", "u", temperature=0, max_tokens=5)
    with pytest.raises(LLMError):
        await _provider(lambda r: httpx.Response(200, json={"weird": 1})).complete("s", "u", temperature=0, max_tokens=5)


async def test_openai_compatible_maps_timeouts():
    def handler(request):
        raise httpx.ReadTimeout("slow", request=request)

    with pytest.raises(LLMTimeoutError):
        await _provider(handler).complete("s", "u", temperature=0, max_tokens=5)
