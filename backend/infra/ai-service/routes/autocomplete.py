import json

import httpx
from fastapi import APIRouter, Query

from config import settings
from models.schemas import AutocompleteResponse

router = APIRouter()

GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions"
AUTOCOMPLETE_MODEL = "llama-3.1-8b-instant"  # fast model, ideal for type-ahead
TIMEOUT_SECONDS = 6.0  # 2s was too tight for a cold HTTPS connection


@router.get("/autocomplete", response_model=AutocompleteResponse)
async def autocomplete(q: str = Query(..., min_length=2)):
    # Autocomplete is a nice-to-have: with no key we simply return no suggestions.
    if not settings.GROQ_API_KEY:
        return AutocompleteResponse(suggestions=[])

    prompt = (
        f"You are a search autocomplete engine for an academic platform. "
        f"The user has typed: '{q}'. "
        f"Provide exactly 4 highly relevant, short autocomplete suggestions (max 4 words each) "
        f"related to AI, computer science, or general science, like Google Search suggestions. "
        f"Output ONLY a JSON object with a single key 'suggestions' containing an array of strings."
    )
    payload = {
        "model": AUTOCOMPLETE_MODEL,
        "messages": [{"role": "user", "content": prompt}],
        "temperature": 0.3,
        "max_tokens": 100,
        # Groq's json_object mode needs an object, hence the 'suggestions' wrapper above.
        "response_format": {"type": "json_object"},
    }
    headers = {
        "Authorization": f"Bearer {settings.GROQ_API_KEY}",
        "Content-Type": "application/json",
        "User-Agent": "IAtech-Autocomplete/1.0",
    }

    try:
        async with httpx.AsyncClient(timeout=TIMEOUT_SECONDS) as client:
            resp = await client.post(GROQ_API_URL, json=payload, headers=headers)
            resp.raise_for_status()
            content = resp.json()["choices"][0]["message"]["content"]
            suggestions = json.loads(content).get("suggestions", [])
            suggestions = [s for s in suggestions if isinstance(s, str)]
            return AutocompleteResponse(suggestions=suggestions[:4])
    except Exception as e:
        # repr(): httpx timeouts have an empty str(), which used to log a blank line.
        print(f"Autocomplete error: {e!r}")
        return AutocompleteResponse(suggestions=[])
