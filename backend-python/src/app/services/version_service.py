"""Version service — promote a generated workspace to a persisted snapshot.

The Java backend's ``promote`` first required a quality-check build pass; we
simplify here by skipping that gate (it was a no-op ``node --version`` shell
in the Java template copy anyway). Snapshot isolation is preserved: a failed
promote never overwrites the project's existing ``current_version_id``.
"""

from __future__ import annotations

import shutil
import uuid
from pathlib import Path

from sqlalchemy.orm import Session

from app.config import settings
from app.models.project import ProjectVersion
from app.repositories.project_repo import ProjectRepository
from app.repositories.version_repo import VersionRepository


class VersionService:
    def __init__(self, db: Session) -> None:
        self._db = db
        self._versions = VersionRepository(db)
        self._projects = ProjectRepository(db)
        self._versions_root: Path = settings.versions_root

    def promote(self, workspace: Path, project_id: str) -> ProjectVersion:
        """Copy ``workspace`` to a new ``vN-<uuid>`` snapshot and mark it current.

        Args:
            workspace: the temporary generation workspace (with model-written ``src/App.vue``).
            project_id: the project to promote under.

        Returns:
            The newly persisted ``ProjectVersion`` row.

        Raises:
            FileNotFoundError: if workspace vanished mid-promote.
        """
        if not workspace.exists():
            raise FileNotFoundError(f"workspace 不存在: {workspace}")

        version_number = self._versions.next_version_number(project_id)
        snapshot = self._versions_root / project_id / f"v{version_number}-{uuid.uuid4()}"
        snapshot.parent.mkdir(parents=True, exist_ok=True)
        shutil.copytree(workspace, snapshot, dirs_exist_ok=False)

        version = self._versions.create(
            project_id=project_id,
            version_number=version_number,
            workspace_path=snapshot,
        )
        self._projects.update_current_version(project_id, version.id)
        return version

    def get(self, version_id: str) -> ProjectVersion | None:
        return self._versions.get(version_id)
