"""Shared pytest fixtures.

Tests use an in-memory SQLite DB so we never touch the real
``backend/data/ai-project-generator.db``. The ``ModelClient`` is mocked so
tests never call DeepSeek.

We avoid pytest's ``tmp_path`` fixture because the host's safe-delete guard
interrupts the test session when it sees bulk directory creation.
"""

from __future__ import annotations

import sys
import uuid
from collections.abc import AsyncIterator
from pathlib import Path

import pytest
import pytest_asyncio
from httpx import ASGITransport, AsyncClient

# Make sure `app` is importable when running from the tests/ dir.
ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "src"))

# Fixed scratch directory inside the repo so the safe-delete guard never sees
# bulk temp dirs being created under the OS temp folder.
_SCRATCH = ROOT / "_scratch"
_SCRATCH.mkdir(exist_ok=True)


@pytest.fixture(autouse=True)
def _isolated_env(monkeypatch: pytest.MonkeyPatch) -> None:
    """Force settings to point at an in-memory SQLite + scratch versions root."""
    # Per-test unique in-memory URL (SQLite uses a separate DB per connection
    # string, so a UUID suffix gives every test its own DB).
    db_id = uuid.uuid4().hex
    monkeypatch.setenv("DATABASE_URL", f"sqlite:///{db_id}.in-memory")
    monkeypatch.setenv("VERSIONS_ROOT", str(_SCRATCH / f"versions-{db_id}"))
    monkeypatch.setenv(
        "GENERATED_TEMPLATE_PATH", str(ROOT.parent / "generated-template")
    )
    monkeypatch.setenv("DEEPSEEK_API_KEY", "test-key-not-real")
    monkeypatch.setenv("DEEPSEEK_BASE_URL", "https://api.deepseek.com/v1")
    monkeypatch.setenv("DEEPSEEK_MODEL_NAME", "deepseek-chat")

    # Force re-import of settings so the new env vars take effect.
    from app import config as config_module
    from app import database as database_module

    in_memory_url = "sqlite://"
    new_engine = database_module._build_engine(in_memory_url)
    new_session_factory = database_module.sessionmaker(
        bind=new_engine, autoflush=False, autocommit=False, future=True
    )
    monkeypatch.setattr(config_module, "settings", config_module.Settings())
    monkeypatch.setattr(database_module, "engine", new_engine)
    monkeypatch.setattr(database_module, "SessionLocal", new_session_factory)
    # Re-init tables in the new in-memory engine.
    from app.database import init_db

    init_db()


@pytest_asyncio.fixture
async def client() -> AsyncIterator[AsyncClient]:
    from app.main import app

    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as ac:
        yield ac


class _FakeModelClient:
    """Async stand-in for ModelClient that returns a canned Vue SFC."""

    def __init__(self, response: str | None = None) -> None:
        self.calls: list[list[dict[str, str]]] = []
        self._response = response or (
            "<template><main><h1>贪吃蛇</h1><p>score: {{ score }}</p></main></template>"
            "<script setup lang=\"ts\">const score = 0</script>"
        )

    async def complete(self, messages: list[dict[str, str]]) -> str:
        self.calls.append(messages)
        return self._response


@pytest.fixture
def fake_model_client() -> _FakeModelClient:
    return _FakeModelClient()
