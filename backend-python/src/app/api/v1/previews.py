"""Preview routes — start / stop / status.

POST   /api/projects/{projectId}/previews?versionId=...
DELETE /api/projects/{projectId}/previews/{previewId}
GET    /api/projects/{projectId}/previews/{previewId}/status
"""

from __future__ import annotations

from pathlib import Path

from fastapi import APIRouter, HTTPException, Query

from app.database import session_scope
from app.repositories.version_repo import VersionRepository
from app.schemas.common import ApiResponse, api_ok
from app.schemas.preview import PreviewRead
from app.services.preview_service import PreviewPortInUseException, PreviewService

router = APIRouter(tags=["previews"])

# A single PreviewService instance per process — holds subprocess handles in-memory.
_preview_service = PreviewService()


def _to_view(view: dict) -> PreviewRead:
    return PreviewRead(
        id=view["id"],
        project_id=view["project_id"],
        version_id=view["version_id"],
        port=view["port"],
        status=view["status"],
        url=view["url"],
    )


@router.post(
    "/projects/{project_id}/previews",
    response_model=ApiResponse[PreviewRead],
)
async def start_preview(project_id: str, version_id: str = Query(..., alias="versionId")):
    """Start a ``vite preview`` subprocess for ``version_id``.

    Returns the preview view on success. Failures map to:
    * 404 — version_id unknown
    * 409 PREVIEW_PORT_IN_USE — port held by orphan vite preview
    * 500 PREVIEW_START_FAILED — npm install / vite startup error (was plain
      ``Internal Server Error`` before, which broke the Console's JSON parser).
    """
    with session_scope() as db:
        version = VersionRepository(db).get(version_id)
        if version is None:
            raise HTTPException(status_code=404, detail=f"版本不存在: {version_id}")
        workspace = Path(version.workspace_path)

    try:
        view = await _preview_service.start(project_id, version_id, workspace)
        return api_ok(_to_view(view))
    except PreviewPortInUseException as exc:
        raise HTTPException(
            status_code=409,
            detail=f"PREVIEW_PORT_IN_USE: {exc}",
        ) from exc
    except RuntimeError as exc:
        # npm install / vite startup failure — was leaking as plain
        # ``Internal Server Error`` which broke the Console's JSON parser.
        raise HTTPException(
            status_code=500,
            detail=f"PREVIEW_START_FAILED: {exc}",
        ) from exc


@router.delete("/projects/{project_id}/previews/{preview_id}", response_model=ApiResponse[None])
async def stop_preview(project_id: str, preview_id: str):
    await _preview_service.stop(preview_id)
    return api_ok(None)


@router.get(
    "/projects/{project_id}/previews/{preview_id}/status",
    response_model=ApiResponse[PreviewRead],
)
async def preview_status(project_id: str, preview_id: str):
    try:
        view = await _preview_service.status(preview_id)
        return api_ok(_to_view(view))
    except ValueError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
