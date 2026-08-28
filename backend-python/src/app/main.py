"""FastAPI application entry point.

Run with::

    uvicorn app.main:app --host 127.0.0.1 --port 8080 --reload

The app listens on 127.0.0.1 only (loopback) and exposes every route under
``/api`` so the Vue Console's existing ``/api`` proxy works unchanged.
"""

from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

from app.api.v1 import router as v1_router
from app.config import settings
from app.database import init_db
from app.schemas.common import api_failure
from app.services.preview_service import PreviewPortInUseException

logger = logging.getLogger("ai_project_generator")
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Initialise DB tables on startup. SSE/preview state lives in-memory only."""
    init_db()
    logger.info("DB initialised at %s", settings.database_url)
    logger.info(
        "DeepSeek model: %s @ %s",
        settings.deepseek_model_name,
        settings.deepseek_base_url,
    )
    if not settings.deepseek_api_key:
        logger.warning(
            "DEEPSEEK_API_KEY is not set in env %s — generation calls will fail.",
            settings.deepseek_api_key_env,
        )
    yield


app = FastAPI(
    title="AI Project Generator Backend",
    version="0.1.0",
    lifespan=lifespan,
)

# Mount v1 router at /api (no version segment in URL — matches Console contract).
app.include_router(v1_router, prefix="/api")


# Map HTTP status codes to envelope error codes the Console can switch on.
_HTTP_CODE_TO_API_CODE = {
    400: "BAD_REQUEST",
    404: "NOT_FOUND",
    405: "METHOD_NOT_ALLOWED",
    409: "CONFLICT",
    422: "VALIDATION_ERROR",
    500: "INTERNAL_ERROR",
}


@app.exception_handler(StarletteHTTPException)
async def _handle_http_exception(_: Request, exc: StarletteHTTPException) -> JSONResponse:
    """Wrap every HTTPException in the standard ``ApiResponse`` envelope.

    Without this, FastAPI returns ``{"detail": "..."}`` — which the Console's
    ``request<T>`` helper cannot parse, surfacing as a confusing
    ``Unexpected token ... is not valid JSON`` error.
    """
    code = _HTTP_CODE_TO_API_CODE.get(exc.status_code, "HTTP_ERROR")
    message = str(exc.detail) if exc.detail else f"HTTP {exc.status_code}"
    return JSONResponse(
        status_code=exc.status_code,
        content=api_failure(code, message).model_dump(),
    )


@app.exception_handler(PreviewPortInUseException)
async def _handle_port_conflict(_: Request, exc: PreviewPortInUseException) -> JSONResponse:
    return JSONResponse(
        status_code=409,
        content=api_failure("PREVIEW_PORT_IN_USE", str(exc)).model_dump(),
    )


@app.exception_handler(ValueError)
async def _handle_value_error(_: Request, exc: ValueError) -> JSONResponse:
    return JSONResponse(
        status_code=400,
        content=api_failure("VALIDATION_ERROR", str(exc)).model_dump(),
    )


@app.get("/health")
def health() -> dict:
    return {"status": "ok", "model": settings.deepseek_model_name}
