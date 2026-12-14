"""Extract one JSON object from free model text (code fences, preamble, trailing prose)."""
import json
import re

_FENCE = re.compile(r"```(?:json)?\s*(.*?)```", re.DOTALL | re.IGNORECASE)


class JsonExtractionError(ValueError):
    pass


def extract_json_object(text: str) -> dict:
    if not text or not text.strip():
        raise JsonExtractionError("The model returned an empty answer")
    candidates: list[str] = [m.group(1) for m in _FENCE.finditer(text)]
    candidates.append(text)
    for candidate in candidates:
        obj = _first_object(candidate)
        if obj is not None:
            return obj
    raise JsonExtractionError("No JSON object found in the model answer")


def _first_object(text: str) -> dict | None:
    decoder = json.JSONDecoder()
    start = text.find("{")
    while start != -1:
        try:
            value, _ = decoder.raw_decode(text, start)
        except json.JSONDecodeError:
            start = text.find("{", start + 1)
            continue
        if isinstance(value, dict):
            return value
        start = text.find("{", start + 1)
    return None
