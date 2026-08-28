"""ModelClient tests — mock the httpx.AsyncClient to drive happy + retry + 4xx paths."""

from __future__ import annotations

import json
from typing import Any
from unittest.mock import AsyncMock

import pytest


def _make_response(status: int, body: dict[str, Any] | None = None):
    """Build a minimal stand-in for httpx.Response."""
    text = json.dumps(body) if body is not None else ""

    class _Response:
        def __init__(self) -> None:
            self.status_code = status
            self.text = text

        def json(self) -> dict[str, Any]:
            return body or {}

    return _Response()


async def test_complete_returns_content_on_2xx() -> None:
    from app.services.model_client import ModelClient

    fake_http = AsyncMock()
    fake_http.post = AsyncMock(
        return_value=_make_response(
            200,
            {"choices": [{"message": {"content": "<template>ok</template>"}}]},
        )
    )
    client = ModelClient(http_client=fake_http)
    content = await client.complete([{"role": "user", "content": "hi"}])
    assert content == "<template>ok</template>"
    fake_http.post.assert_awaited_once()


async def test_complete_raises_when_key_missing(monkeypatch: pytest.MonkeyPatch) -> None:
    from app.services import model_client as mc
    from app.services.model_client import ModelClient

    # Force the API key env var name to one that's not set.
    monkeypatch.setattr(mc.settings, "deepseek_api_key_env", "NOPE_NOT_SET_KEY")
    client = ModelClient(http_client=AsyncMock())
    with pytest.raises(mc.ModelException, match="API Key"):
        await client.complete([{"role": "user", "content": "x"}])


async def test_complete_raises_on_4xx_that_is_not_429() -> None:
    from app.services.model_client import ModelClient

    fake_http = AsyncMock()
    fake_http.post = AsyncMock(return_value=_make_response(401, {"error": "unauthorized"}))
    client = ModelClient(http_client=fake_http)
    with pytest.raises(Exception):  # noqa: PT011 — ModelException is a RuntimeError
        await client.complete([{"role": "user", "content": "x"}])
    # 4xx (except 429) must not be retried — exactly one call.
    assert fake_http.post.await_count == 1


async def test_complete_retries_on_429_then_succeeds(monkeypatch: pytest.MonkeyPatch) -> None:
    from app.services import model_client as mc
    from app.services.model_client import ModelClient

    fake_http = AsyncMock()
    fake_http.post = AsyncMock(
        side_effect=[
            _make_response(429, {"error": "rate limited"}),
            _make_response(
                200,
                {"choices": [{"message": {"content": "<template>ok</template>"}}]},
            ),
        ]
    )
    # Patch asyncio.sleep so the test does not actually sleep.
    monkeypatch.setattr(mc.asyncio, "sleep", AsyncMock(return_value=None))
    client = ModelClient(http_client=fake_http)
    content = await client.complete([{"role": "user", "content": "x"}])
    assert content == "<template>ok</template>"
    assert fake_http.post.await_count == 2
