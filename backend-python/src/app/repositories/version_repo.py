"""ProjectVersion repository."""

from __future__ import annotations

from pathlib import Path

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.project import ProjectVersion


class VersionRepository:
    def __init__(self, db: Session) -> None:
        self._db = db

    def get(self, version_id: str) -> ProjectVersion | None:
        return self._db.get(ProjectVersion, version_id)

    def next_version_number(self, project_id: str) -> int:
        stmt = select(func.max(ProjectVersion.version_number)).where(
            ProjectVersion.project_id == project_id
        )
        current = self._db.scalar(stmt) or 0
        return current + 1

    def create(
        self,
        project_id: str,
        version_number: int,
        workspace_path: Path,
    ) -> ProjectVersion:
        version = ProjectVersion(
            project_id=project_id,
            version_number=version_number,
            workspace_path=str(workspace_path),
        )
        self._db.add(version)
        self._db.flush()
        return version
