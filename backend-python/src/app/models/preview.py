"""PreviewInstance ORM model + status enum."""

from __future__ import annotations

import enum
import uuid
from datetime import datetime, timezone

from sqlalchemy import DateTime, Enum, ForeignKey, Integer, String
from sqlalchemy.orm import Mapped, mapped_column

from app.database import Base


def _utcnow() -> datetime:
    return datetime.now(timezone.utc)


def _new_uuid() -> str:
    return str(uuid.uuid4())


class PreviewStatus(str, enum.Enum):
    STARTING = "STARTING"
    RUNNING = "RUNNING"
    FAILED = "FAILED"
    STOPPED = "STOPPED"


class PreviewInstance(Base):
    __tablename__ = "preview_instances"

    id: Mapped[str] = mapped_column(String, primary_key=True, default=_new_uuid)
    project_id: Mapped[str] = mapped_column(String, ForeignKey("projects.id"), nullable=False)
    version_id: Mapped[str] = mapped_column(
        String, ForeignKey("project_versions.id"), nullable=False
    )
    port: Mapped[int] = mapped_column(Integer, nullable=False)
    process_id: Mapped[int | None] = mapped_column(Integer, nullable=True)
    status: Mapped[PreviewStatus] = mapped_column(
        Enum(PreviewStatus), nullable=False, default=PreviewStatus.STARTING
    )
    created_at: Mapped[datetime] = mapped_column(DateTime, nullable=False, default=_utcnow)
    updated_at: Mapped[datetime] = mapped_column(
        DateTime, nullable=False, default=_utcnow, onupdate=_utcnow
    )
