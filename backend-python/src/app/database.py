"""SQLAlchemy 2.0 (sync) engine + session factory.

SQLite is used in loopback mode only. The schema is created via ``Base.metadata.create_all``
which mirrors the original Flyway ``V1__create_core_tables.sql`` for the four tables we
actually need (projects, project_versions, generation_tasks, preview_instances). The other
tables (workflow_runs, file_manifests, patch_records, quality_reports, model_configs) are
intentionally dropped — they belong to visual-edit / Runner features that the current
generation flow does not invoke.
"""

from __future__ import annotations

from collections.abc import Iterator
from contextlib import contextmanager

from sqlalchemy import create_engine
from sqlalchemy.engine import Engine
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker
from sqlalchemy.pool import StaticPool

from app.config import settings


class Base(DeclarativeBase):
    """Declarative base for all ORM models."""


def _build_engine(database_url: str) -> Engine:
    """Build a SQLAlchemy engine.

    For in-memory SQLite (``sqlite://`` or ``sqlite:///:memory:``) we force
    ``StaticPool`` so every session sees the same in-memory DB — otherwise
    SQLAlchemy would create a new empty in-memory DB per pooled connection,
    breaking ``init_db`` + tests.
    """
    if database_url.startswith("sqlite"):
        connect_args = {"check_same_thread": False}
        if database_url in ("sqlite://", "sqlite:///:memory:"):
            return create_engine(
                database_url,
                future=True,
                connect_args=connect_args,
                poolclass=StaticPool,
            )
        return create_engine(database_url, future=True, connect_args=connect_args)
    return create_engine(database_url, future=True)


engine: Engine = _build_engine(settings.database_url)
SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, future=True)


@contextmanager
def session_scope() -> Iterator[Session]:
    """Context-managed DB session that commits on success, rolls back on error.

    Usage::

        with session_scope() as db:
            db.add(project)
    """
    session = SessionLocal()
    try:
        yield session
        session.commit()
    except Exception:
        session.rollback()
        raise
    finally:
        session.close()


def init_db() -> None:
    """Create all tables that do not yet exist.

    Safe to call on every startup — SQLAlchemy skips tables that are already present,
    so the existing Java-era DB is preserved.
    """
    # Import here so models register with Base before create_all runs.
    from app import models  # noqa: F401

    Base.metadata.create_all(bind=engine)
