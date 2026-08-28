"""Task schemas — mirrors Java ``TaskView`` and ``TaskEvent``.

JSON output uses camelCase (``projectId``, ``retryCount``, ``errorMessage``)
to match the Console's ``Task`` interface in ``console/src/api/types.ts``.
"""

from __future__ import annotations

from pydantic import BaseModel, ConfigDict
from pydantic.alias_generators import to_camel


_READ_CONFIG: ConfigDict = ConfigDict(
    from_attributes=True,
    alias_generator=to_camel,
    populate_by_name=True,
)


class TaskRead(BaseModel):
    model_config = _READ_CONFIG

    id: str
    project_id: str
    state: str
    retry_count: int
    error_message: str | None = None


class TaskEvent(BaseModel):
    """SSE payload, named ``task`` on the wire.

    Field names match the Java ``TaskEvent`` record verbatim so the Console's
    ``TaskNode`` interface (``{ node, status, error? }``) deserialises correctly.
    """

    node: str
    status: str
    error: str | None = None
