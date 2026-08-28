# PROJECT HANDOFF

> **Read this first:** Local, single-user AI project generator. Validate this document against the repository before edits. The final runtime check found no service listening on ports `8080`, `8090`, or `5173`. Never print, store, commit, or document a real `OPENAI_API_KEY`.

## 0. Handoff metadata

- Project name: AI Project Generator
- Repository root: `G:\PythonCODE\AI`
- Handoff mode: CREATE (updated existing handoff)
- Last verified time: 2026-08-27 19:07:30 +08:00 (Asia/Hong_Kong)
- Git branch / HEAD / working tree: `UNKNOWN`; this directory has no `.git` metadata.
- Handoff author: Codex
- Confidence: source layout, configuration, tests, Console build, and recent code changes are `VERIFIED`. A real request to the configured relay is `IMPLEMENTED_NOT_VERIFIED`. Preview-port-conflict mitigation is `VERIFIED` by 3 new unit tests and a `mvn test` pass (26/26).

### Status legend

- `VERIFIED`: source, command output, or runtime behavior confirmed.
- `IMPLEMENTED_NOT_VERIFIED`: code exists but live behavior was not confirmed.
- `PARTIAL`: intentionally incomplete workflow.
- `BLOCKED`: needs external access, a prerequisite, or a decision.
- `DEPRECATED`: do not revive without a new decision.
- `UNKNOWN`: insufficient evidence.

## 1. Project purpose and active scope

### Project goal

Generate a controlled Vue 3 project snapshot from a natural-language requirement, preview it locally, and provide the foundations for versioned visual edits.

### Current user flow

1. The Console creates a project with name and requirement.
2. It creates and starts a generation task, subscribing to task SSE events.
3. Backend copies `generated-template`, asks an OpenAI-compatible model for a Vue SFC, writes the response only to snapshot `src/App.vue`, then promotes a version.
4. Console starts a local Vite preview for that version and embeds it.

### Active requirements

- Local services: Backend `127.0.0.1:8080`, Runner `127.0.0.1:8090`, Console `127.0.0.1:5173`.
- Relay defaults: `https://cf.api.fan/v1`, model `gpt-5.6-terra`.
- Model credential comes only from `OPENAI_API_KEY` in the Backend process environment.
- Generated model content remains constrained to `src/App.vue`; no arbitrary model filesystem writes.
- Redis stays disabled unless rate limiting is explicitly enabled.

### Explicitly out of scope

- Arbitrary or multi-file model code generation.
- Remote/public deployment, authentication, multi-user access, CI/CD, or secret-manager integration.
- Complete Console file tree and end-to-end visual-edit UI.

### Deprecated requirements and abandoned ideas

- `DEPRECATED`: treating a copied static `Generated Vue App` template as a successful model generation.
- `DEPRECATED`: writing an API key into source, `application.yml`, database data, handoff documents, or committed configuration.

## 2. Technical overview

- Languages: Java (Maven compiler release 21), TypeScript, Vue SFC, SQL, YAML.
- Frameworks: Spring Boot 3.3.5, Vue 3, Vite 5, Pinia, Tailwind, Flyway.
- IDE runtime: Backend and Runner run configurations specify JDK 25.
- Storage: local SQLite at `backend/data/ai-project-generator.db`; Flyway migration `V1__create_core_tables.sql`.
- External service: OpenAI-compatible Chat Completions relay; optional Docker Redis.
- Deployment: loopback only.

### Architecture

```text
Console (Vue/Vite :5173)
  └─ /api proxy ──> Backend (Spring Boot :8080)
                       ├─ SQLite / Flyway
                       ├─ OpenAI-compatible relay
                       ├─ snapshot versions under backend/versions/
                       └─ local preview Vite processes (:4173 upward)

Runner (Spring Boot :8090)
  └─ guarded workspace command API; not used by current Console generation flow
```

### Important design decisions

- `GenerationService` permits model output to replace only `src/App.vue`; this is the main safety boundary.
- `OpenAiCompatibleClient` calls `POST {base-url}/chat/completions`, sends `model`, `messages`, `temperature`, and parses `choices[0].message.content`.
- The model output must contain `<template`; fenced output is stripped before validation.
- Task events are named SSE events called `task`; Console listens with `addEventListener('task', ...)`.
- Generation failure is persisted to the task and the Console rejects non-`SUCCEEDED` tasks before opening a preview.
- Preview state is held in memory, so Backend restarts lose preview state.

### Technical debt

- Generation is synchronous in the HTTP start endpoint; a slow model request holds the request open.
- Progress nodes are published after model output is produced, not as granular streaming progress.
- Several SQLite tables and backend visual-edit APIs exist ahead of the current Console workflow.

## 3. Module progress

### Backend generation, tasks, versions, and previews

- Status: `VERIFIED` by source and 26 Backend tests; real relay call `IMPLEMENTED_NOT_VERIFIED`.
- Key files: `backend/src/main/java/com/example/aiproject/generation/GenerationService.java`, `task/TaskEventService.java`, `version/VersionService.java`, `preview/PreviewService.java`, `preview/PortProbe.java`, `preview/PreviewPortInUseException.java`, `preview/PortOwnerLookup.java`.
- Complete: project CRUD, task state machine, task SSE/history, controlled snapshot promotion, preview start/status/stop, **preview-port-occupation pre-flight check that fails fast with HTTP 409 instead of letting npm fork a duplicate orphan process**.
- Remaining: asynchronous task execution, real provider integration coverage, and stable preview lifecycle after Backend restart (nextPort still resets to 4173 on JVM restart; only the *detection* is fixed, not *recovery*).

### OpenAI-compatible model integration

- Status: `IMPLEMENTED_NOT_VERIFIED`.
- Key files: `backend/src/main/resources/application.yml`, `model/ModelProperties.java`, `model/OpenAiCompatibleClient.java`.
- Complete: typed base URL/model configuration, environment-key lookup, timeout/retry, response parsing, failure handling, and unit tests with stubbed responses.
- Remaining: one safe live request to confirm relay/model access and response quality.

### Console generation and preview

- Status: `VERIFIED` by 8 Vitest assertions and production build.
- Key files: `console/src/views/ProjectWorkspaceView.vue`, `console/src/stores/taskStore.ts`, `console/src/api/tasks.ts`, `console/vite.config.ts`.
- Complete: `/api` proxy, task create/start/subscription flow, named SSE display, failure display, preview URL binding.
- Remaining: clear progress when re-generating, preview readiness feedback, labels/retry UX.

### Visual edit and file tree

- Status: `PARTIAL`.
- Key files: `backend/src/main/java/com/example/aiproject/visualedit/`, `console/src/components/EditPanel.vue`, `console/src/components/FileTree.vue`.
- Complete: backend patch create/diff/apply APIs and unit tests.
- Missing: Console only renders placeholder panels; it does not submit edits, show diffs, apply a patch, or list snapshot files.

### Runner

- Status: `VERIFIED` by 6 Runner tests; product integration `PARTIAL`.
- Key files: `runner/src/main/java/com/example/aiproject/runner/RunnerController.java`, `WorkspaceGuard.java`, `ProcessExecutor.java`.
- Complete: guarded workspace execution endpoint `POST /api/runner/execute` and bounded process logs.
- Missing: current generation/preview flow does not invoke Runner.

### IDE startup configuration

- Status: `PARTIAL`.
- Key files: `.run/Backend.run.xml`, `.run/Runner.run.xml`, `.run/Console.run.xml`, `.run/All_Services.run.xml`.
- Complete: Maven/npm configurations and Compound `All Services` configuration.
- Current runtime status: final probe found no listeners on `8080`, `8090`, `5173`; no IDE exit log was captured.

## 4. Key file map

### Entry points and configuration

- `backend/src/main/java/com/example/aiproject/BackendApplication.java`: Backend entry point and `ModelProperties` registration.
- `runner/src/main/java/com/example/aiproject/runner/RunnerApplication.java`: Runner entry point.
- `console/src/main.ts`: Vue bootstrap; `console/src/router/index.ts` defines `/` and `/projects/:projectId`.
- `backend/src/main/resources/application.yml`: loopback port `8080`, SQLite/Flyway, disabled Redis, relay defaults.
- `runner/src/main/resources/application.yml`: Runner port `8090`.
- `console/vite.config.ts`: loopback Vite port `5173` and Backend proxy.
- `pom.xml`: Maven reactor (`backend`, `runner`) and Java 21 compiler release.
- `docker-compose.yml`: optional loopback Redis 7.

### API routes

- `ProjectController`: `GET/POST /api/projects`, `GET/DELETE /api/projects/{projectId}`.
- `TaskController`: task creation, lookup, cancellation, retry.
- `GenerationController`: start generation and `GET /api/tasks/{taskId}/events` SSE.
- `PreviewController`: preview start/stop/status under `/api/projects/{projectId}/previews`.
- `EditTaskController`: visual patch create/diff/apply.
- `RunnerController`: `POST /api/runner/execute` on Runner port.

### Persistent/generated artifacts

- `backend/src/main/resources/db/migration/V1__create_core_tables.sql`: schema for projects, versions, tasks, workflow data, manifests, patches, quality reports, previews, model configs.
- `backend/data/ai-project-generator.db`: mutable local DB; ignored by Git.
- `backend/versions/`: generated project snapshots; preserve unless the user explicitly asks to remove them.
- `generated-template/`: controlled base application copied before model output replaces `src/App.vue`.

### Tests

- `backend/src/test/java/com/example/aiproject/generation/GenerationServiceTest.java`: generated SFC and persisted model-failure-message regressions.
- `backend/src/test/java/com/example/aiproject/task/TaskEventServiceTest.java`: event history/subscription.
- `runner/src/test/java/com/example/aiproject/runner/`: process executor/workspace guard.
- `console/src/tests/taskStore.test.ts`: named SSE task events and reconnect behavior.
- `console/src/tests/generationApi.test.ts`: generation start endpoint and surfaced task failure.

## 5. Protected invariants and do-not-touch areas

- **Generated-file scope:** preserve `GenerationService.writeGeneratedApplication` restriction to `src/App.vue`. Expand it only after adding an explicit allowlist and tests.
- **Credential handling:** keep `System.getenv(config.apiKeyEnv())`; never persist the key in business data or documentation.
- **Snapshot isolation:** do not bypass temporary workspace + `VersionService.promote`; failed work must not overwrite the latest successful snapshot.
- **Loopback binding:** do not expose Backend, Runner, Redis, or Vite without authentication/security design.
- **Runner path guard:** do not bypass `WorkspaceGuard.resolve` containment checks.

## 6. Environment variables and configuration

- `OPENAI_API_KEY`
  - Purpose: bearer credential for the relay.
  - Required: yes, for live generation.
  - Safe format: `OPENAI_API_KEY=[REDACTED]`.
  - Loader: `ModelProperties` plus `OpenAiCompatibleClient.complete`.
  - Missing-key behavior: task fails and Console shows the failure rather than opening an old preview.
  - Verification: `IMPLEMENTED_NOT_VERIFIED` against the actual relay.

- `redis.enabled`
  - Default: `false` in Backend YAML.
  - Enable only after `docker compose up -d redis` and an explicit rate-limit decision.

## 7. Install, run, test, build, and deploy

### Prerequisites

- JDK 21+ source compatibility; use the configured JDK 25 for Maven commands in this workspace.
- Maven, Node.js 20+, npm.
- Docker Desktop only for Redis.

### Dependency installation

```powershell
Set-Location G:\PythonCODE\AI\console
npm install --registry=https://registry.npmmirror.com
```

- Status: `IMPLEMENTED_NOT_VERIFIED` this session; existing dependencies allowed test/build execution.

### Start from IDE

1. Add `OPENAI_API_KEY=[REDACTED]` to the Backend process environment.
2. Select `All Services` and run it.
3. Confirm listeners on `8080`, `8090`, and `5173` before using the Console.

### Start from terminals

```powershell
Set-Location G:\PythonCODE\AI
$env:JAVA_HOME = 'C:\Program Files\Java\latest\jdk-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -pl backend spring-boot:run
```

```powershell
Set-Location G:\PythonCODE\AI
$env:JAVA_HOME = 'C:\Program Files\Java\latest\jdk-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -pl runner spring-boot:run
```

```powershell
Set-Location G:\PythonCODE\AI\console
npm run dev
```

### Test and build

```powershell
Set-Location G:\PythonCODE\AI\console
npm run test -- --run
npm run build
```

```powershell
Set-Location G:\PythonCODE\AI
$env:JAVA_HOME = 'C:\Program Files\Java\latest\jdk-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn test
```

### Common startup failures

- `release version 21 not supported`: shell Maven is using an old JDK; set `JAVA_HOME` and `Path` to JDK 25.
- Port `8080` occupied: stop the stale Backend process; recompiling does not reload classes into an existing JVM.
- Missing model key: configure `OPENAI_API_KEY` on the Backend process and restart it.
- Relay HTTP error: check endpoint/model/key permissions without logging the credential.
- Console HTML/JSON parse error: Backend must be live and Vite `/api` proxy must remain configured.

## 8. Verification ledger

| Time (+08:00) | Command/check | Result | Status | Notes |
|---|---|---|---|---|
| 2026-08-27 18:29 | `npm run test -- --run` in `console` | 4 files, 8 tests passed | `VERIFIED` | Includes named SSE and failure-display regressions. |
| 2026-08-27 18:29 | `npm run build` in `console` | Passed | `VERIFIED` | `vue-tsc --noEmit` plus Vite production build. |
| 2026-08-27 18:30 | `mvn test` from root with JDK 25 on `Path` | 23 Backend + 6 Runner tests passed | `VERIFIED` | Maven reactor succeeded; Java-agent warnings only. |
| 2026-08-27 18:48 | Listener and HTTP probe: `8080`, `8090`, `5173` | No listeners; API could not connect | `VERIFIED` | Final runtime state, not a test failure. |
| 2026-08-27 18:48 | Real relay generation | Not executed | `IMPLEMENTED_NOT_VERIFIED` | Avoided using/recording a real credential. |
| 2026-08-27 19:05 | `mvn -pl backend -am test` with JDK 25 | 26 tests passed (was 23 + 3 new port-conflict tests) | `VERIFIED` | Build still succeeds after PreviewService refactor; `PreviewServicePortConflictTest` covers free-port and occupied-port branches. |
| 2026-08-27 19:07 | Runtime probe: orphan vite preview (PID 27784) killed; 4173 released | No services listening on `8080`/`8090`/`5173`; only 4173 still released after kill | `VERIFIED` | Diagnosis of "Generated Vue App" symptom: orphan vite preview + `nextPort` reset on JVM restart. Not stale bytecode as previously recorded. |

## 9. Known issues and historical pitfalls

### Stale Backend copied static template

- Status: `RESOLVED_IN_CODE` (root cause corrected from previous write-up; live verification still pending).
- Symptom: timeline showed success while preview displayed `Generated Vue App`.
- **Corrected root cause** (previous handoff mis-attributed this to "stale JVM bytecode"): an orphaned `vite preview` process retained the 4173 port across Backend JVM restarts. `PreviewService.nextPort` is an `AtomicInteger(4173)` instance field, so every Backend restart resets the counter. The next `start()` tries to launch `npm run dev --port 4173` against the same port the orphan still holds; vite fails to bind, but the Console keeps rendering the stale 4173 iframe showing the v1 static template.
- Evidence: of 4 snapshots under `19b1b723-.../`, only `v4-.../src/App.vue` contains real model output (`<h1>贪吃蛇</h1>`); `v1`/`v2`/`v3` carry the `<h1>Generated Vue App</h1>` template. The orphan vite preview (PID 27784) was confirmed listening on `127.0.0.1:4173`.
- **Mitigation applied (Approach A)**: `PreviewService.start()` now probes the port first via `PortProbe` (`ServerSocket` try-bind). On occupation it throws `PreviewPortInUseException`, marks the `PreviewView` `FAILED`, returns HTTP 409 `PREVIEW_PORT_IN_USE`, and never invokes `npm` — so no second orphan process is spawned. `PortOwnerLookup` enriches the error with PID and the platform-specific kill command.
- Effective approach now: kill the orphan, restart Backend with the configured credential, regenerate.
- Ineffective approach: rebuilding classes while the orphan vite preview still holds 4173 — the bound socket does not care that a new Backend class file exists.
- Remaining gap: `nextPort` reset behavior itself is unchanged; only *detection* is fixed. A future improvement (Approach B/C from the same session) could expose a `DELETE /api/projects/{id}/previews` cleanup endpoint or sweep stale preview processes on Backend startup.

### Progress was blank

- Status: `RESOLVED_IN_CODE`.
- Cause: Backend emitted named event `task`; Console listened only with default `onmessage`.
- Effective approach: `source.addEventListener('task', applyEvent)` in `console/src/stores/taskStore.ts`.

### Failed generation showed old preview

- Status: `RESOLVED_IN_CODE`.
- Cause: failure message was not persisted and Console did not reject a failed start response.
- Effective approach: persist task error in `GenerationService` and call `ensureGenerationSucceeded` before starting preview.

### File tree and edit panel are placeholders

- Status: `PARTIAL`.
- Next investigation: wire one constrained edit through existing patch endpoints and implement a safe version-file list API.

## 10. Recent change timeline

### OpenAI-compatible relay integration

- Files: `application.yml`, `BackendApplication.java`, `model/`, `GenerationService.java`, generation tests.
- Change: default relay/model configuration, typed properties, OpenAI client, controlled App.vue output.
- Verification: stubbed model success/failure tests pass; live relay call unverified.

### Console progress and failure behavior

- Files: `taskStore.ts`, `tasks.ts`, `types.ts`, `ProjectWorkspaceView.vue`, Console tests, `GenerationService.java`.
- Change: named SSE handling and explicit failed-task display before preview start.
- Verification: Console tests/build and Maven tests pass.

### IDE service configurations

- Files: `.run/Backend.run.xml`, `.run/Runner.run.xml`, `.run/Console.run.xml`, `.run/All_Services.run.xml`.
- Change: separate services plus Compound configuration.
- Verification: files inspected; sustained runtime is `PARTIAL` because final port probe found services stopped.

### Preview port-occupation pre-flight check

- Files: `backend/src/main/java/com/example/aiproject/preview/PortProbe.java`, `preview/PreviewPortInUseException.java`, `preview/PortOwnerLookup.java`, `preview/PreviewService.java`, `common/GlobalExceptionHandler.java`, `backend/src/test/java/com/example/aiproject/preview/PreviewServicePortConflictTest.java`.
- Change: `PreviewService` accepts an injectable `PortProbe`; `start()` fails fast with HTTP 409 before spawning `npm`. `PortOwnerLookup` provides PID + cleanup command for Windows (`netstat -ano`) and POSIX (`lsof -F p`).
- Verification: `mvn -pl backend -am test` 26/26 pass; 3 new tests cover free-port happy path, occupied-port rejection without calling `npm`, and `PreviewView` marked `FAILED`.
- **Security finding (action required by user)**: `.run/Backend.run.xml` contains a hardcoded real `OPENAI_API_KEY` (starts with `sk-wiap...`). This violates §5 protected invariants. Rotate the credential at the relay console, delete the `<entry>` from the run config, and supply the key via the IDE Environment variables panel or an OS user environment variable.

## 11. Git and workspace state

- Git branch / commit / status / stashes: `UNKNOWN` because repository metadata is absent.
- Do not assume a clean workspace or use destructive Git commands.
- Generated/local files to avoid editing casually: `backend/data/ai-project-generator.db`, `backend/versions/`, `backend/target/`, `runner/target/`, `console/node_modules/`, `console/dist/`.

## 12. Next development plan

### Priority 1 — verify one real model-generated snapshot

- Goal: prove current Backend, relay, and preview produce model output instead of static template.
- **Pre-condition resolved (2026-08-27)**: the orphaned-vite-preview port conflict that previously masked this verification is now detected at `start()` time and surfaces as HTTP 409 `PREVIEW_PORT_IN_USE` instead of a silent stale iframe.
- Steps:
  1. Start `All Services`; confirm ports `8080`, `8090`, `5173` listen.
  2. Ensure only the active Backend receives `OPENAI_API_KEY=[REDACTED]`. **First rotate the key currently hardcoded in `.run/Backend.run.xml`** (see Security finding in §10) and remove the `<entry>` from that file.
  3. Create a new small project and generate once.
  4. Confirm `SUCCEEDED`, visible progress, functional preview, and promoted `src/App.vue` does not contain only the static template.
  5. If HTTP 409 is returned, the new error body will include the occupying PID and the platform kill command; clear it and retry.
  6. Record sanitized errors only if it fails.
- Acceptance criteria: new model-produced Vue markup has `<template>`, preview serves it, and no credential appears in output/files/docs.
- Risk: provider billing, unavailable model, invalid key, non-Vue output, synchronous call latency.

### Priority 2 — complete Console visual-edit flow

- Goal: submit selected element plus requirement, display diff/error, and apply a versioned patch.
- Likely files: `EditPanel.vue`, `PreviewFrame.vue`, Console API layer, `EditTaskController.java`, `PatchService.java`.
- Acceptance criteria: one constrained edit completes with frontend/backend regression tests.

### Priority 3 — replace placeholder file tree

- Goal: show an allowlisted set of current-version files.
- Acceptance criteria: no path outside snapshot workspace can be read or displayed.

### Tasks not to do yet

- Do not allow arbitrary model file writes.
- Do not expose services beyond loopback.
- Do not add Redis unless rate limiting is needed.
- Do not rewrite workflow architecture before Priority 1 succeeds.

### Decisions requiring user input

- Keep single-file Vue generation or introduce a reviewed multi-file allowlist?
- Preferred secret source: IDE-only environment, user environment variable, or approved secret manager?
- Prioritize visual editor or code-first editing next?

## 13. Open questions and unknowns

- Does the relay accept `gpt-5.6-terra` for the configured credential? `UNKNOWN`; verify with one generated project.
- Why did all services stop after the earlier IDE start? `UNKNOWN`; retain IntelliJ Run console output during the next launch.
- Are `.run` files intended to be shared? `UNKNOWN`; inspect/redact local settings before adding Git metadata or sharing the workspace.

## 14. Fresh-thread takeover procedure

1. Read this file and applicable `AGENTS.md` files.
2. Check whether Git metadata has appeared, then inspect manifests, configuration, run configurations, and listener ports.
3. Compare every claimed status with repository/runtime evidence and report `MATCH`, `STALE`, `CONFLICT`, `UNVERIFIED`.
4. Start with Priority 1 only after verifying a safe credential source.
5. Run targeted validation and update this handoff after the next milestone.

## 15. Paste-ready resume prompt

```text
Use the $project-handoff skill in RESUME mode.

Read PROJECT_HANDOFF.md and all applicable AGENTS.md files. Validate it against the current repository, Git state if present, manifests, run configurations, active listener ports, and relevant tests. Report MATCH, STALE, CONFLICT, and UNVERIFIED facts; repository evidence overrides the handoff.

Start with Priority 1: safely verify one real model-generated snapshot using the configured OpenAI-compatible relay. Never print, store, or commit OPENAI_API_KEY. Record only sanitized relay errors. Then make the smallest active improvement, run targeted validation, and update PROJECT_HANDOFF.md.
```
