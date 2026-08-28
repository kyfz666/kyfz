"""Preview schemas.

JSON output uses camelCase (``projectId``, ``versionId``) to match the
Console's ``Preview`` interface in ``console/src/api/types.ts``.
"""

from __future__ import annotations

from pydantic import BaseModel, ConfigDict
from pydantic.alias_generators import to_camel


_READ_CONFIG: ConfigDict = ConfigDict(
    from_attributes=True,
    alias_generator=to_camel,
    populate_by_name=True,
)


class PreviewCreate(BaseModel):
    version_id: str


class PreviewRead(BaseModel):
    model_config = _READ_CONFIG

    id: str
    project_id: str
    version_id: str
    port: int
    status: str
    url: str
