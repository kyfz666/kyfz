"""API v1 router aggregation.

The Console calls routes under ``/api/...`` (no version segment), so we mount
this router at ``/api`` in ``main.py``.
"""

from fastapi import APIRouter

from app.api.v1.generation import router as generation_router
from app.api.v1.previews import router as previews_router
from app.api.v1.projects import router as projects_router
from app.api.v1.tasks import router as tasks_router

router = APIRouter()
router.include_router(projects_router)
router.include_router(tasks_router)
router.include_router(generation_router)
router.include_router(previews_router)

__all__ = ["router"]
