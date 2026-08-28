"""The ``ApiResponse<T>`` envelope that wraps every JSON response.

Mirrors the Java ``com.example.aiproject.common.ApiResponse`` shape so the
Console's ``request<T>`` helper (which unwraps ``data`` and throws on
``error``) works unchanged.
"""

from __future__ import annotations

from typing import Generic, TypeVar

from pydantic import BaseModel

T = TypeVar("T")


class ApiError(BaseModel):
    code: str
    message: str


class ApiResponse(BaseModel, Generic[T]):
    success: bool
    data: T | None = None
    error: ApiError | None = None


def api_ok(data: T | None = None) -> ApiResponse[T]:
    return ApiResponse(success=True, data=data, error=None)


def api_failure(code: str, message: str) -> ApiResponse[None]:
    return ApiResponse(success=False, data=None, error=ApiError(code=code, message=message))
