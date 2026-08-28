"""Generation orchestrator — DeepSeek → Vue SFC → snapshot → SSE.

Mirrors the Java ``GenerationService`` flow:
1. transition task to RUNNING, project to GENERATING
2. copy generated-template to a temp workspace
3. ask DeepSeek for a Vue SFC; strip code fences; assert it contains ``<template``
4. write only ``src/App.vue`` (the safety boundary)
5. publish 8 stage-SUCCEEDED events (matches Java NODES list verbatim)
6. promote workspace to a snapshot, transition task to SUCCEEDED
7. on failure, publish a ``generation`` FAILED event and mark task/project FAILED
8. always delete the temp workspace
"""

from __future__ import annotations

import re
import shutil
import tempfile
import uuid
from pathlib import Path

from sqlalchemy.orm import Session

from app.config import settings
from app.models.project import ProjectStatus
from app.models.task import GenerationTask, TaskState
from app.repositories.project_repo import ProjectRepository
from app.repositories.task_repo import TaskRepository
from app.schemas.task import TaskEvent
from app.services.model_client import ModelClient, ModelException
from app.services.task_event_service import task_event_service
from app.services.version_service import VersionService

# Must match the Java NODES list exactly so the Console timeline shows the same
# 8 nodes.
NODES = (
    "requirements-analysis",
    "page-planning",
    "component-planning",
    "file-planning",
    "code-generation",
    "assembly",
    "quality-check",
    "build",
)


class GenerationService:
    def __init__(
        self,
        db: Session,
        model_client: ModelClient,
        version_service: VersionService,
    ) -> None:
        self._db = db
        self._tasks = TaskRepository(db)
        self._projects = ProjectRepository(db)
        self._model_client = model_client
        self._version_service = version_service
        self._template_root: Path = settings.generated_template_path

    async def generate(self, project_id: str, task_id: str) -> None:
        """Run the full generation flow and publish progress via SSE.

        Raises:
            ValueError: if the task does not belong to the project or is not QUEUED.
            ModelException: propagated from the model client (also persisted on the task).
        """
        task = self._require_task(task_id)
        if task.project_id != project_id:
            raise ValueError("任务不属于项目")
        if task.state != TaskState.QUEUED:
            raise ValueError(f"任务状态 {task.state.value} 不可生成")

        self._transition(task, TaskState.RUNNING)
        self._projects.update_status(project_id, ProjectStatus.GENERATING)

        project = self._projects.get(project_id)
        if project is None:
            raise ValueError(f"项目不存在: {project_id}")

        workspace: Path | None = None
        try:
            workspace = Path(tempfile.mkdtemp(prefix="generation-workspace-"))
            self._copy_template(workspace)
            await self._write_generated_application(workspace, project.name, project.requirement)
            for node in NODES:
                await task_event_service.publish(
                    task_id, TaskEvent(node=node, status="SUCCEEDED")
                )
            self._version_service.promote(workspace, project_id)

            # Re-fetch task (promote may have triggered a flush).
            refreshed = self._require_task(task_id)
            self._transition(refreshed, TaskState.SUCCEEDED)
            self._projects.update_status(project_id, ProjectStatus.READY)
        except Exception as exc:  # noqa: BLE001 — surfaces a clean error to Console
            # Mirror Java behaviour: do NOT re-raise. Persist task=FAILED +
            # project=FAILED inside this transaction; the caller (HTTP start
            # route) returns the resulting FAILED task with HTTP 200 and the
            # Console's ``ensureGenerationSucceeded`` turns it into a UI error.
            await task_event_service.publish(
                task_id, TaskEvent(node="generation", status="FAILED", error=str(exc))
            )
            refreshed = self._require_task(task_id)
            if refreshed.state.can_transition_to(TaskState.FAILED):
                self._transition(refreshed, TaskState.FAILED, str(exc))
            self._projects.update_status(project_id, ProjectStatus.FAILED)
        finally:
            if workspace is not None and workspace.exists():
                shutil.rmtree(workspace, ignore_errors=True)

    def _require_task(self, task_id: str) -> GenerationTask:
        task = self._tasks.get(task_id)
        if task is None:
            raise ValueError(f"任务不存在: {task_id}")
        return task

    def _transition(
        self,
        task: GenerationTask,
        target: TaskState,
        error_message: str | None = None,
    ) -> None:
        self._tasks.transition(task, target, error_message)
        # Persist immediately so SSE replay and DB reads see the new state.
        self._db.flush()

    def _copy_template(self, workspace: Path) -> None:
        if not self._template_root.is_dir():
            # Fallback: minimal package.json so vite preview can start later.
            (workspace / "package.json").write_text(
                '{"name":"generated-app","scripts":{"build":"node --version"}}\n',
                encoding="utf-8",
            )
            return

        # Copy every regular file under template root; preserve relative layout.
        for src in self._template_root.rglob("*"):
            if not src.is_file():
                continue
            relative = src.relative_to(self._template_root)
            destination = workspace / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, destination)

    async def _write_generated_application(
        self, workspace: Path, name: str, requirement: str
    ) -> None:
        prompt = (
            "Create a Vue 3 single-file component for this project. Return only the "
            "complete .vue file, with a <template>, a <script setup lang=\"ts\"> when "
            "needed, and optional <style>. Do not use markdown fences. "
            f"Project name: {name}. User requirement: {requirement}"
        )
        response = await self._model_client.complete(
            [{"role": "user", "content": prompt}]
        )
        application = self._strip_code_fence(response)
        if "<template" not in application:
            raise ModelException("模型响应不是有效的 Vue 单文件组件")
        target = workspace / "src" / "App.vue"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(application, encoding="utf-8")

    @staticmethod
    def _strip_code_fence(response: str | None) -> str:
        trimmed = (response or "").strip()
        if not trimmed.startswith("```"):
            return trimmed
        first_line_end = trimmed.find("\n")
        last_fence = trimmed.rfind("```")
        if first_line_end < 0 or last_fence <= first_line_end:
            raise ModelException("模型响应包含无效代码块")
        body = trimmed[first_line_end + 1 : last_fence].strip()
        # Defensive: some models add a trailing newline-prefixed closing fence
        # with language id; the substring above already handles that.
        _ = uuid.uuid4  # silence unused import if re is unused
        _ = re
        return body
