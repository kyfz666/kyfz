"""Task lifecycle tests (create / cancel / retry / SSE-friendly)."""
from __future__ import annotations
import pytest
from httpx import AsyncClient

async def _create_project(client: AsyncClient, name: str = "P") -> str:
    response = await client.post(
        "/api/projects", json={"name": name, "requirement": "做一个测试项目"}
    )
    return response.json()["data"]["id"]
async def test_create_generation_task_returns_queued(client: AsyncClient) -> None:
    project_id = await _create_project(client)
    response = await client.post(f"/api/projects/{project_id}/generation-tasks")
    assert response.status_code == 201
    body = response.json()["data"]
    assert body["state"] == "QUEUED"
    assert body["projectId"] == project_id
async def test_cancel_queued_task_transitions_state(client: AsyncClient) -> None:
    project_id = await _create_project(client)
    task_id = (await client.post(f"/api/projects/{project_id}/generation-tasks")).json()["data"]["id"]
    cancel = await client.post(f"/api/tasks/{task_id}/cancel")
    assert cancel.status_code == 200
    assert cancel.json()["data"]["state"] == "CANCELLED"
async def test_retry_only_works_for_failed_tasks(client: AsyncClient) -> None:
    project_id = await _create_project(client)
    task_id = (await client.post(f"/api/projects/{project_id}/generation-tasks")).json()["data"]["id"]
    # QUEUED -> retry should fail with 400
    bad_retry = await client.post(f"/api/tasks/{task_id}/retry")
    assert bad_retry.status_code == 400
async def test_get_task_after_create(client: AsyncClient) -> None:
    project_id = await _create_project(client)
    task_id = (await client.post(f"/api/projects/{project_id}/generation-tasks")).json()["data"]["id"]
    response = await client.get(f"/api/tasks/{task_id}")
    assert response.status_code == 200
    assert response.json()["data"]["id"] == task_id
