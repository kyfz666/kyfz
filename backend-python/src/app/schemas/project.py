"""Project request/response schemas.

All Read schemas emit camelCase JSON keys (``currentVersionId`` instead of
``current_version_id``) so the Console's TypeScript interfaces
(``console/src/api/types.ts``) deserialize unchanged.
"""

from __future__ import annotations

from pydantic import BaseModel, ConfigDict
from pydantic.alias_generators import to_camel


_READ_CONFIG: ConfigDict = ConfigDict(
    from_attributes=True,
    alias_generator=to_camel,
    populate_by_name=True,
)


class ProjectCreate(BaseModel):
    name: str
    requirement: str


class ProjectRead(BaseModel):
    model_config = _READ_CONFIG

    id: str
    name: str
    requirement: str
    status: str
    current_version_id: str | None
