"""Task routes — create / get / cancel / retry / SSE events.

Mirrors Java TaskController:
- POST /api/projects/{projectId}/generation-tasks        -> create
- POST /api/projects/{projectId}/generation-tasks/{id}/start  -> (see generation.py)
- GET  /api/tasks/{id}                                     -> get
- POST /api/tasks/{id}/cancel                             -> cancel
- POST /api/tasks/{id}/retry                               -> retry
- GET  /api/tasks/{id}/events                              -> SSE (event name "task")
"""

from __future__ import annotations

import json

from fastapi import APIRouter, HTTPException, Request
from sse_starlette.sse import EventSourceResponse

from app.database import session_scope
from app.models.task import GenerationTask, TaskState
from app.schemas.common import ApiResponse, api_ok
from app.schemas.task import TaskRead
from app.services.task_event_service import task_event_service
from app.services.task_service import TaskService

router = APIRouter(tags=["tasks"])


def _to_read(task: GenerationTask) -> TaskRead:
    return TaskRead(
        id=task.id,
        project_id=task.project_id,
        state=task.state.value if hasattr(task.state, "value") else str(task.state),
        retry_count=task.retry_count,
        error_message=task.error_message,
    )


# ---- generation-task create (nested under /projects/{projectId}) ----

@router.post(
    "/projects/{project_id}/generation-tasks",
    response_model=ApiResponse[TaskRead],
    status_code=201,
)
def create_generation_task(project_id: str):
    with session_scope() as db:
        task = TaskService(db).create(project_id)
        return api_ok(_to_read(task))


# ---- /api/tasks/{id} ... ----

@router.get("/tasks/{task_id}", response_model=ApiResponse[TaskRead])
def get_task(task_id: str):
    with session_scope() as db:
        task = TaskService(db).get(task_id)
        if task is None:
            raise HTTPException(status_code=404, detail=f"任务不存在: {task_id}")
        return api_ok(_to_read(task))


@router.post("/tasks/{task_id}/cancel", response_model=ApiResponse[TaskRead])
def cancel_task(task_id: str):
    try:
        with session_scope() as db:
            task = TaskService(db).cancel(task_id)
            return api_ok(_to_read(task))
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc


@router.post("/tasks/{task_id}/retry", response_model=ApiResponse[TaskRead])
def retry_task(task_id: str):
    try:
        with session_scope() as db:
            task = TaskService(db).retry(task_id)
            return api_ok(_to_read(task))
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc


@router.get("/tasks/{task_id}/events")
async def task_events(task_id: str, request: Request):
    """SSE stream — event name is ``task``, data is JSON TaskEvent.

    Console listens via ``EventSource.addEventListener('task', ...)`` and also
    falls back to ``onmessage``. Both receive the same JSON payload.
    """
    queue = task_event_service.subscribe(task_id)

    async def event_generator():
        try:
            while True:
                if await request.is_disconnected():
                    return
                try:
                    event = await __import__("asyncio").wait_for(queue.get(), timeout=15.0)
                except __import__("asyncio").TimeoutError:
                    # Heartbeat comment keeps the connection alive through proxies.
                    yield {"comment": "ping"}
                    continue
                yield {
                    "event": "task",
                    "data": event.model_dump_json(),
                }
        finally:
            task_event_service.unsubscribe(task_id, queue)

    return EventSourceResponse(event_generator())
