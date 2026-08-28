"""Application configuration loaded from environment / .env.

The DeepSeek API key is read only from the process environment — never persisted
to the database, source, or handoff documents (matches the Java backend invariant).

All default paths are resolved relative to ``backend-python/`` (the directory
containing this package's grandparent) so launching ``uvicorn`` from any CWD
works without surprises.
"""

from __future__ import annotations

import os
from pathlib import Path

from dotenv import load_dotenv
from pydantic import field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

# Resolve repo-relative paths based on this file's location, not CWD.
# __file__ = backend-python/src/app/config.py
_APP_DIR = Path(__file__).resolve().parent          # .../backend-python/src/app
_SRC_DIR = _APP_DIR.parent                          # .../backend-python/src
_BACKEND_ROOT = _SRC_DIR.parent                      # .../backend-python
_PROJECT_ROOT = _BACKEND_ROOT.parent                 # G:\PythonCODE\AI

_DEFAULT_DB_FILE = _BACKEND_ROOT / "data" / "ai-project-generator.db"
_DEFAULT_VERSIONS_ROOT = _BACKEND_ROOT / "versions"
_DEFAULT_TEMPLATE_PATH = _PROJECT_ROOT / "generated-template"

# Load .env into os.environ BEFORE Settings is constructed. This way the
# DEEPSEEK_API_KEY line in .env is reachable via os.environ.get() at runtime
# (the key is intentionally NOT a Settings field so it is never logged or
# serialised — pydantic-settings alone would only assign env values to
# declared fields and leave os.environ untouched).
load_dotenv(_BACKEND_ROOT / ".env", override=False)


class Settings(BaseSettings):
    """Strongly-typed settings sourced from the environment.

    The DeepSeek API key is **not** declared here so that it is never logged or
    serialised; retrieve it via ``Settings().deepseek_api_key`` which reads
    ``os.environ`` directly at call time.
    """

    model_config = SettingsConfigDict(
        # Resolve .env from the backend-python root, not CWD.
        env_file=str(_BACKEND_ROOT / ".env"),
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    # Server
    host: str = "127.0.0.1"
    port: int = 8080

    # Database — absolute path so SQLite opens from any CWD.
    database_url: str = f"sqlite:///{_DEFAULT_DB_FILE.as_posix()}"

    # DeepSeek model
    deepseek_base_url: str = "https://api.deepseek.com/v1"
    deepseek_model_name: str = "deepseek-chat"
    deepseek_api_key_env: str = "DEEPSEEK_API_KEY"
    deepseek_timeout_seconds: float = 60.0
    deepseek_max_retries: int = 2

    # Paths — absolute by default, but a user can still override via env.
    generated_template_path: Path = _DEFAULT_TEMPLATE_PATH
    versions_root: Path = _DEFAULT_VERSIONS_ROOT

    @field_validator("generated_template_path", "versions_root")
    @classmethod
    def _normalise_path(cls, value: Path) -> Path:
        # Resolve relative paths against the backend-python root so they work
        # regardless of the CWD the user launched uvicorn from.
        if not value.is_absolute():
            value = (_BACKEND_ROOT / value).resolve()
        return value.expanduser().resolve()

    @property
    def deepseek_api_key(self) -> str | None:
        """Read the DeepSeek API key from the environment on demand.

        Returning None lets the caller surface a clean "key not configured" error
        without ever storing the value on this object. ``load_dotenv`` ran at
        module import so .env's ``DEEPSEEK_API_KEY`` is already in os.environ.
        """
        return os.environ.get(self.deepseek_api_key_env)


settings = Settings()
