"""Project service."""

from __future__ import annotations

from sqlalchemy.orm import Session

from app.models.project import Project, ProjectStatus
from app.repositories.project_repo import ProjectRepository
from app.schemas.project import ProjectCreate


class ProjectService:
    def __init__(self, db: Session) -> None:
        self._repo = ProjectRepository(db)
        self._db = db

    def list_all(self) -> list[Project]:
        return self._repo.list_all()

    def get(self, project_id: str) -> Project | None:
        return self._repo.get(project_id)

    def create(self, payload: ProjectCreate) -> Project:
        return self._repo.create(payload.name, payload.requirement)

    def delete(self, project_id: str) -> bool:
        return self._repo.delete(project_id)

    def update_status(self, project_id: str, status: ProjectStatus) -> None:
        self._repo.update_status(project_id, status)
