"""Project repository."""

from __future__ import annotations

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.project import Project, ProjectStatus


class ProjectRepository:
    def __init__(self, db: Session) -> None:
        self._db = db

    def list_all(self) -> list[Project]:
        return list(self._db.scalars(select(Project).order_by(Project.created_at.desc())))

    def get(self, project_id: str) -> Project | None:
        return self._db.get(Project, project_id)

    def create(self, name: str, requirement: str) -> Project:
        project = Project(name=name, requirement=requirement, status=ProjectStatus.CREATED)
        self._db.add(project)
        self._db.flush()
        return project

    def delete(self, project_id: str) -> bool:
        project = self.get(project_id)
        if project is None:
            return False
        self._db.delete(project)
        return True

    def update_status(self, project_id: str, status: ProjectStatus) -> None:
        project = self.get(project_id)
        if project is None:
            raise ValueError(f"项目不存在: {project_id}")
        project.status = status

    def update_current_version(self, project_id: str, version_id: str) -> None:
        project = self.get(project_id)
        if project is None:
            raise ValueError(f"项目不存在: {project_id}")
        project.current_version_id = version_id
