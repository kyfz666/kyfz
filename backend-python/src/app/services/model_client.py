"""DeepSeek (OpenAI-compatible) chat completion client.

Uses httpx async so the generation pipeline stays fully async — important for
streaming SSE progress events back to the Console without blocking the event loop.
"""

from __future__ import annotations

import asyncio

import httpx

from app.config import settings


class ModelException(RuntimeError):
    """Raised when the model call fails for any reason."""


class ModelClient:
    """Async DeepSeek Chat Completions client with bounded retry.

    The API key is fetched from the environment on every call (never cached on
    the instance) so rotating the key takes effect without a service restart.
    """

    def __init__(self, http_client: httpx.AsyncClient | None = None) -> None:
        self._http = http_client or httpx.AsyncClient(
            timeout=settings.deepseek_timeout_seconds
        )

    async def complete(self, messages: list[dict[str, str]]) -> str:
        """Call DeepSeek chat completions and return ``choices[0].message.content``.

        Args:
            messages: OpenAI-style chat messages (``{"role": ..., "content": ...}``).

        Returns:
            The model's textual content response.

        Raises:
            ModelException: on missing key, HTTP failure, or malformed response.
        """
        api_key = settings.deepseek_api_key
        if not api_key:
            raise ModelException(
                f"DeepSeek API Key 未配置 (env: {settings.deepseek_api_key_env})"
            )

        url = settings.deepseek_base_url.rstrip("/") + "/chat/completions"
        payload = {
            "model": settings.deepseek_model_name,
            "messages": messages,
            "temperature": 0,
        }
        headers = {
            "Authorization": f"Bearer {api_key}",
            "Content-Type": "application/json",
        }

        last_exc: Exception | None = None
        for attempt in range(settings.deepseek_max_retries + 1):
            try:
                resp = await self._http.post(url, json=payload, headers=headers)
                if 200 <= resp.status_code < 300:
                    return self._extract_content(resp.json())
                last_exc = ModelException(f"DeepSeek 返回 HTTP {resp.status_code}: {resp.text[:200]}")
                # 4xx (except 429) is non-retryable
                if resp.status_code < 500 and resp.status_code != 429:
                    break
            except httpx.HTTPError as exc:
                last_exc = exc
            if attempt < settings.deepseek_max_retries:
                await asyncio.sleep(0.1 * (2 ** attempt))

        raise ModelException("DeepSeek 请求失败") from last_exc

    @staticmethod
    def _extract_content(body: dict) -> str:
        choices = body.get("choices") or []
        if not choices:
            raise ModelException("DeepSeek 响应缺少 choices")
        content = (choices[0].get("message") or {}).get("content")
        if not isinstance(content, str):
            raise ModelException("DeepSeek 响应缺少 choices[0].message.content")
        return content
