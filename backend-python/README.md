# AI Project Generator Backend (FastAPI)

A Python reimplementation of the original Java/Spring Boot backend, configured to use **DeepSeek** as the model provider.

## Stack

- **FastAPI** + Pydantic v2 + SQLAlchemy 2.0 (sync) + sse-starlette
- **DeepSeek** (`deepseek-chat`) via the OpenAI-compatible Chat Completions API
- SQLite at `./data/ai-project-generator.db` (reuses the original Java DB schema)
- Port `8080` (loopback only; matches the Console `/api` proxy)

## Setup

```powershell
# 1. Create venv and install deps
Set-Location G:\PythonCODE\AI\backend-python
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -e ".[dev]"

# 2. Configure DeepSeek
copy .env.example .env
# edit .env: paste your DeepSeek API key (sk-...)
```

## Run

```powershell
# Activate venv, then:
uvicorn app.main:app --host 127.0.0.1 --port 8080 --reload
```

## Console integration

The Vue Console (`console/`) does not need any changes:
- Its `/api` proxy already targets `127.0.0.1:8080`
- All routes (`/api/projects`, `/api/tasks`, `/api/tasks/{id}/events`, `/api/projects/{id}/previews`) match the original Java backend contract verbatim.

## Tests

```powershell
pytest
```

## Safety boundaries (preserved from Java version)

- The model output replaces only `src/App.vue` inside the workspace snapshot — no arbitrary file writes.
- The DeepSeek API key is read from the environment (`DEEPSEEK_API_KEY`); it is never written into source code, the database, logs, or handoff documents.
- Preview processes bind to `127.0.0.1` only.
- Preview start probes the port first and fails fast with HTTP 409 `PREVIEW_PORT_IN_USE` when an orphan `vite preview` is still holding it.
