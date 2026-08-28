"""Generation start route — exercised with a mocked DeepSeek client."""

from __future__ import annotations

from typing import Any
from unittest.mock import patch

import pytest
from httpx import AsyncClient

VALID_VUE_SFC = (
    "<template>\n  <main class=\"game-shell\">\n    <h1>贪吃蛇</h1>\n"
    "    <p>score: {{ score }}</p>\n  </main>\n</template>\n"
    "<script setup lang=\"ts\">\nconst score = 0\n</script>\n"
)


async def _bootstrap_project_and_task(client: AsyncClient) -> tuple[str, str]:
    project = await client.post(
        "/api/projects", json={"name": "贪吃蛇", "requirement": "做一个贪吃蛇游戏"}
    )
    project_id = project.json()["data"]["id"]
    task = await client.post(f"/api/projects/{project_id}/generation-tasks")
    return project_id, task.json()["data"]["id"]



async def test_start_generation_with_mock_model_succeeds(client: AsyncClient) -> None:
    project_id, task_id = await _bootstrap_project_and_task(client)

    fake_client = _make_fake_model_client(VALID_VUE_SFC)
    with patch("app.api.v1.generation.ModelClient", return_value=fake_client):
        response = await client.post(
            f"/api/projects/{project_id}/generation-tasks/{task_id}/start"
        )

    assert response.status_code == 200, response.text
    body = response.json()["data"]
    assert body["state"] == "SUCCEEDED"

    # The mock must have been called exactly once with a user prompt.
    assert len(fake_client.calls) == 1
    assert "贪吃蛇" in fake_client.calls[0][0]["content"]

    # Project status must be READY and a current version must be assigned.
    project_response = await client.get(f"/api/projects/{project_id}")
    project = project_response.json()["data"]
    assert project["status"] == "READY"
    assert project["currentVersionId"] is not None



async def test_start_generation_propagates_model_failure(client: AsyncClient) -> None:
    project_id, task_id = await _bootstrap_project_and_task(client)

    fake_client = _make_fake_model_client("not a vue file")
    with patch("app.api.v1.generation.ModelClient", return_value=fake_client):
        response = await client.post(
            f"/api/projects/{project_id}/generation-tasks/{task_id}/start"
        )

    # Mirror Java behaviour: model failure does NOT surface as a non-200 —
    # the task is persisted as FAILED and the Console's
    # ``ensureGenerationSucceeded`` turns the FAILED task into a UI error.
    assert response.status_code == 200, response.text
    # Task must be persisted as FAILED.
    task_response = await client.get(f"/api/tasks/{task_id}")
    assert task_response.json()["data"]["state"] == "FAILED"
    # Project status must reflect failure too.
    project_response = await client.get(f"/api/projects/{project_id}")
    assert project_response.json()["data"]["status"] == "FAILED"


def _make_fake_model_client(response: str) -> Any:
    class _Fake:
        def __init__(self) -> None:
            self.calls: list[list[dict[str, str]]] = []

        async def complete(self, messages: list[dict[str, str]]) -> str:
            self.calls.append(messages)
            return response

    return _Fake()
