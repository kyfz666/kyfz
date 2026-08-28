"""PreviewService port-conflict tests — Approach A ported to Python."""
from __future__ import annotations
import pytest
from app.services.preview_service import (
    PreviewPortInUseException,
    PreviewService,
)
async def test_start_rejects_when_port_in_use(tmp_path) -> None:
    workspace = tmp_path / "ws"
    workspace.mkdir()
    (workspace / "package.json").write_text("{}")
    service = PreviewService(port_probe=lambda port: True)  # always busy
    # Force the next port to 4173 so the error message is deterministic.
    service._next_port = 4173
    with pytest.raises(PreviewPortInUseException) as exc_info:
        await service.start("proj-id", "version-id", workspace)
    assert exc_info.value.port == 4173
    assert "4173" in str(exc_info.value)
    # The service must mark the preview as FAILED in-memory.
    failed = [v for v in service._previews.values() if v["status"] == "FAILED"]
    assert len(failed) == 1
async def test_stop_is_idempotent() -> None:
    service = PreviewService()
    # stop() on an unknown id is a no-op (mirrors Java stopIsIdempotent).
    await service.stop("never-started")
