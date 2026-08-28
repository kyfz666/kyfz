"""Generation start route.

POST /api/projects/{projectId}/generation-tasks/{taskId}/start

Runs the full generate() flow synchronously inside the HTTP request — same as
the Java backend did. The SSE listeners (already subscribed by Console) receive
progress events while the request is in flight.
"""

from __future__ import annotations

from fastapi import APIRouter, HTTPException
from sqlalchemy.orm import Session

from app.database import session_scope
from app.models.task import GenerationTask
from app.schemas.common import ApiResponse, api_ok
from app.schemas.task import TaskRead
from app.services.generation_service import GenerationService
from app.services.model_client import ModelClient, ModelException
from app.services.version_service import VersionService

router = APIRouter(tags=["generation"])


def _to_read(task: GenerationTask) -> TaskRead:
    return TaskRead(
        id=task.id,
        project_id=task.project_id,
        state=task.state.value if hasattr(task.state, "value") else str(task.state),
        retry_count=task.retry_count,
        error_message=task.error_message,
    )


@router.post(
    "/projects/{project_id}/generation-tasks/{task_id}/start",
    response_model=ApiResponse[TaskRead],
)
async def start_generation(project_id: str, task_id: str):
    """Run generation synchronously; the SSE route streams progress in parallel.

    The Java backend's ``GenerationService`` catches model failures internally
    and persists task=FAILED + project=FAILED before returning normally. We
    mirror that here so the HTTP response carries the FAILED task; the
    Console's ``ensureGenerationSucceeded`` helper turns that into a UI error.
    """
    model_client = ModelClient()
    try:
        with session_scope() as db:
            version_service = VersionService(db)
            service = GenerationService(db, model_client, version_service)
            await service.generate(project_id, task_id)
            task = service._require_task(task_id)  # noqa: SLF001 — internal use here
            return api_ok(_to_read(task))
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
