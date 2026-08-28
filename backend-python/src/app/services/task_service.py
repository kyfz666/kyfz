"""Task service — create / cancel / retry."""

from __future__ import annotations

from sqlalchemy.orm import Session

from app.models.task import GenerationTask, TaskState
from app.repositories.task_repo import TaskRepository


class TaskService:
    def __init__(self, db: Session) -> None:
        self._repo = TaskRepository(db)
        self._db = db

    def get(self, task_id: str) -> GenerationTask | None:
        return self._repo.get(task_id)

    def create(self, project_id: str) -> GenerationTask:
        return self._repo.create(project_id)

    def cancel(self, task_id: str) -> GenerationTask:
        task = self._require_task(task_id)
        if not task.state.can_transition_to(TaskState.CANCELLED):
            raise ValueError(f"任务状态 {task.state.value} 不可取消")
        self._repo.transition(task, TaskState.CANCELLED)
        return task

    def retry(self, task_id: str) -> GenerationTask:
        task = self._require_task(task_id)
        if task.state != TaskState.FAILED:
            raise ValueError("只有 FAILED 状态的任务可重试")
        return self._repo.increment_retry(task)

    def _require_task(self, task_id: str) -> GenerationTask:
        task = self._repo.get(task_id)
        if task is None:
            raise ValueError(f"任务不存在: {task_id}")
        return task
