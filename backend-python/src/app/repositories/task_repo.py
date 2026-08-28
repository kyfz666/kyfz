"""GenerationTask repository."""

from __future__ import annotations

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.task import GenerationTask, TaskState


class TaskRepository:
    def __init__(self, db: Session) -> None:
        self._db = db

    def get(self, task_id: str) -> GenerationTask | None:
        return self._db.get(GenerationTask, task_id)

    def list_by_project(self, project_id: str) -> list[GenerationTask]:
        stmt = select(GenerationTask).where(GenerationTask.project_id == project_id)
        return list(self._db.scalars(stmt).order_by(GenerationTask.created_at.desc()))

    def create(self, project_id: str) -> GenerationTask:
        task = GenerationTask(project_id=project_id, state=TaskState.QUEUED)
        self._db.add(task)
        self._db.flush()
        return task

    def transition(
        self,
        task: GenerationTask,
        target: TaskState,
        error_message: str | None = None,
    ) -> GenerationTask:
        if not task.state.can_transition_to(target):
            raise ValueError(
                f"非法任务状态迁移: {task.state.value} -> {target.value}"
            )
        task.state = target
        if error_message is not None:
            task.error_message = error_message
        self._db.flush()
        return task

    def increment_retry(self, task: GenerationTask) -> GenerationTask:
        # Retry resets the task to QUEUED and bumps retry_count.
        task.state = TaskState.QUEUED
        task.retry_count += 1
        task.error_message = None
        self._db.flush()
        return task
