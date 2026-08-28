"""Project routes — GET/POST /api/projects, GET/DELETE /api/projects/{id}."""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import session_scope
from app.schemas.common import ApiResponse, api_failure, api_ok
from app.schemas.project import ProjectCreate, ProjectRead
from app.services.project_service import ProjectService

router = APIRouter(prefix="/projects", tags=["projects"])


def _to_read(project) -> ProjectRead:
    return ProjectRead(
        id=project.id,
        name=project.name,
        requirement=project.requirement,
        status=project.status.value if hasattr(project.status, "value") else str(project.status),
        current_version_id=project.current_version_id,
    )


@router.get("", response_model=ApiResponse[list[ProjectRead]])
def list_projects():
    with session_scope() as db:
        projects = ProjectService(db).list_all()
        return api_ok([_to_read(p) for p in projects])


@router.post("", response_model=ApiResponse[ProjectRead], status_code=status.HTTP_201_CREATED)
def create_project(payload: ProjectCreate):
    with session_scope() as db:
        project = ProjectService(db).create(payload)
        return api_ok(_to_read(project))


@router.get("/{project_id}", response_model=ApiResponse[ProjectRead])
def get_project(project_id: str):
    with session_scope() as db:
        project = ProjectService(db).get(project_id)
        if project is None:
            raise HTTPException(status_code=404, detail=f"项目不存在: {project_id}")
        return api_ok(_to_read(project))


@router.delete("/{project_id}", response_model=ApiResponse[None])
def delete_project(project_id: str):
    with session_scope() as db:
        deleted = ProjectService(db).delete(project_id)
        if not deleted:
            raise HTTPException(status_code=404, detail=f"项目不存在: {project_id}")
        return api_ok(None)
