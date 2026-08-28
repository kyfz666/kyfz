"""Preview repository (in-memory mirror; persisted for diagnostics only).

The Java backend held preview state in-memory because Backend restarts lose preview
state anyway. We follow the same pattern: process handles live in
``PreviewService``; the DB row is written for forensics only.
"""

from __future__ import annotations

from sqlalchemy.orm import Session

from app.models.preview import PreviewInstance, PreviewStatus


class PreviewRepository:
    def __init__(self, db: Session) -> None:
        self._db = db

    def save(self, preview: PreviewInstance) -> PreviewInstance:
        self._db.merge(preview)
        self._db.flush()
        return preview

    def get(self, preview_id: str) -> PreviewInstance | None:
        return self._db.get(PreviewInstance, preview_id)

    def update_status(self, preview_id: str, status: PreviewStatus) -> None:
        preview = self.get(preview_id)
        if preview is not None:
            preview.status = status
