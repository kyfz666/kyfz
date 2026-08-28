"""Project CRUD tests."""
from __future__ import annotations
import pytest
from httpx import AsyncClient
async def test_create_project_returns_201_with_envelope(client: AsyncClient) -> None:
    response = await client.post(
        "/api/projects",
        json={"name": "贪吃蛇", "requirement": "做一个贪吃蛇游戏"},
    )
    assert response.status_code == 201
    body = response.json()
    assert body["success"] is True
    assert body["data"]["name"] == "贪吃蛇"
    assert body["data"]["status"] == "CREATED"
    assert body["data"]["currentVersionId"] is None
async def test_list_projects_returns_what_was_created(client: AsyncClient) -> None:
    await client.post("/api/projects", json={"name": "P1", "requirement": "r1"})
    await client.post("/api/projects", json={"name": "P2", "requirement": "r2"})
    response = await client.get("/api/projects")
    assert response.status_code == 200
    names = [p["name"] for p in response.json()["data"]]
    assert "P1" in names and "P2" in names
async def test_get_unknown_project_returns_404(client: AsyncClient) -> None:
    response = await client.get("/api/projects/does-not-exist")
    assert response.status_code == 404
async def test_delete_project_then_get_404(client: AsyncClient) -> None:
    create = await client.post("/api/projects", json={"name": "X", "requirement": "r"})
    project_id = create.json()["data"]["id"]
    delete = await client.delete(f"/api/projects/{project_id}")
    assert delete.status_code == 200
    assert delete.json()["success"] is True
    get = await client.get(f"/api/projects/{project_id}")
    assert get.status_code == 404
