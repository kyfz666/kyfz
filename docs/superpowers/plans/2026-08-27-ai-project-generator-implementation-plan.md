# AI 项目生成器 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建一个本机单用户 AI 前端项目生成平台，支持自然语言生成固定技术栈的 Vue 应用、质量检查、本地预览和元素级增量修改。

**Architecture:** 采用模块化单体 Spring Boot 控制中心加独立本地 Runner。控制中心负责业务状态、LangGraph4j 工作流和 AI 适配；Runner 只执行白名单文件与构建操作；Vue 控制台通过 REST/SSE 与控制中心交互。

**Tech Stack:** Java 21、Spring Boot 3.x、Maven、LangChain4j、LangGraph4j、SQLite、Flyway、Redis/Redisson、Vue 3、TypeScript、Vite、Tailwind CSS、Pinia、Vitest。

## Global Constraints

- 只生成 Vue 3 + TypeScript + Vite + Tailwind CSS 前端项目。
- 控制中心、Runner 和预览默认只监听 `127.0.0.1`。
- 不实现登录、多租户、动态后端、动态数据库、云端部署和 Kubernetes。
- AI 不得输出或执行任意 Shell；Runner 只接受预定义操作。
- 每次成功生成或修改创建不可变版本；失败不得覆盖最近可用版本。
- 每个任务最多自动修复两轮，并支持取消、超时、重试和重启恢复。
- 文件访问必须限制在项目工作区，拒绝路径穿越和超大文件。
- API 使用 Redis `RRateLimiter` 与 Spring AOP 按 IP、接口和任务类型限流。
- 每个任务结束必须运行针对性测试并报告实际命令和结果。

---

### Task 1: 创建多模块工程骨架

**Files:**
- Create: `pom.xml`
- Create: `backend/pom.xml`
- Create: `runner/pom.xml`
- Create: `console/package.json`
- Create: `console/vite.config.ts`
- Create: `console/src/main.ts`
- Create: `generated-template/package.json`
- Create: `README.md`
- Test: `backend/src/test/java/com/example/aiproject/ArchitectureSmokeTest.java`

**Interfaces:**
- Produces Maven modules `backend` and `runner`, a Vite app in `console`, and a buildable `generated-template`.

- [ ] **Step 1: Write the failing smoke test**

Create `ArchitectureSmokeTest` that asserts the Spring application context can load with test profile and the package root is `com.example.aiproject`.

- [ ] **Step 2: Run the smoke test and verify it fails**

Run: `mvn -pl backend test -Dtest=ArchitectureSmokeTest`
Expected: FAIL because the application class and module configuration do not exist.

- [ ] **Step 3: Add the minimal module and frontend skeleton**

Add Java 21 compiler settings, Spring Boot dependency management, a `BackendApplication`, a `RunnerApplication`, and a Vite Vue entry point. Keep dependencies limited to those in the Tech Stack.

- [ ] **Step 4: Run build and smoke test**

Run: `mvn test`
Expected: PASS for `ArchitectureSmokeTest`.

- [ ] **Step 5: Commit**

Run: `git add pom.xml backend runner console generated-template README.md && git commit -m "chore: create project skeleton"`.

### Task 2: Implement project, version and task persistence

**Files:**
- Create: `backend/src/main/resources/db/migration/V1__create_core_tables.sql`
- Create: `backend/src/main/java/com/example/aiproject/project/Project.java`
- Create: `backend/src/main/java/com/example/aiproject/project/ProjectRepository.java`
- Create: `backend/src/main/java/com/example/aiproject/project/ProjectService.java`
- Create: `backend/src/main/java/com/example/aiproject/project/ProjectController.java`
- Create: `backend/src/main/java/com/example/aiproject/task/Task.java`
- Create: `backend/src/main/java/com/example/aiproject/task/TaskState.java`
- Create: `backend/src/main/java/com/example/aiproject/task/TaskService.java`
- Create: `backend/src/main/java/com/example/aiproject/task/TaskController.java`
- Test: `backend/src/test/java/com/example/aiproject/project/ProjectServiceTest.java`
- Test: `backend/src/test/java/com/example/aiproject/task/TaskStateTest.java`

**Interfaces:**
- `ProjectService.create(String name, String requirement)` returns `ProjectView`.
- `ProjectService.list()` returns `List<ProjectView>`.
- `TaskService.createGenerationTask(UUID projectId)` returns `TaskView`.
- `TaskState` values are `QUEUED`, `RUNNING`, `WAITING_RETRY`, `SUCCEEDED`, `FAILED`, `CANCELED`.

- [ ] **Step 1: Write tests for project creation and legal task transitions**

Cover blank-name validation, creation of a `DRAFT` project, legal `QUEUED → RUNNING → SUCCEEDED`, and rejection of `SUCCEEDED → RUNNING`.

- [ ] **Step 2: Run focused tests and verify they fail**

Run: `mvn -pl backend test -Dtest=ProjectServiceTest,TaskStateTest`
Expected: FAIL because persistence and services are absent.

- [ ] **Step 3: Add Flyway schema and JDBC repositories**

Create tables for projects, project versions, generation tasks, workflow runs/events, file manifests, patch records, quality reports, preview instances and model configs. Use UUID identifiers, UTC timestamps and explicit status columns.

- [ ] **Step 4: Implement services and REST endpoints**

Implement project CRUD, task creation, task lookup, cancellation and retry. Return a consistent JSON envelope and map validation errors to `VALIDATION_ERROR`.

- [ ] **Step 5: Run tests and verify persistence**

Run: `mvn -pl backend test -Dtest=ProjectServiceTest,TaskStateTest`
Expected: PASS and Flyway migration succeeds against a temporary SQLite database.

- [ ] **Step 6: Commit**

Run: `git add backend && git commit -m "feat: add project version and task persistence"`.

### Task 3: Build the safe local Runner

**Files:**
- Create: `runner/src/main/java/com/example/aiproject/runner/RunnerApplication.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/RunnerOperation.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/RunnerRequest.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/RunnerResult.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/WorkspaceGuard.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/ProcessExecutor.java`
- Create: `runner/src/main/java/com/example/aiproject/runner/RunnerController.java`
- Test: `runner/src/test/java/com/example/aiproject/runner/WorkspaceGuardTest.java`
- Test: `runner/src/test/java/com/example/aiproject/runner/ProcessExecutorTest.java`

**Interfaces:**
- `ProcessExecutor.execute(RunnerOperation operation, Path workspace, Duration timeout)` returns `RunnerResult`.
- `WorkspaceGuard.resolve(Path projectRoot, String relativePath)` returns a normalized path only when it remains under `projectRoot`.
- `RunnerOperation` is limited to `INIT`, `WRITE_FILES`, `CHECK`, `BUILD`, `START_PREVIEW`, `STOP_PREVIEW`, `READ_LOGS`.

- [ ] **Step 1: Write path traversal and command allowlist tests**
- [ ] **Step 2: Run `mvn -pl runner test -Dtest=WorkspaceGuardTest,ProcessExecutorTest` and verify failure**
- [ ] **Step 3: Implement normalized path checks and fixed command mapping**
- [ ] **Step 4: Implement virtual-thread process execution, timeout termination and log capture**
- [ ] **Step 5: Run focused tests and verify PASS**
- [ ] **Step 6: Commit with message `feat: add safe local runner`**

### Task 4: Add OpenAI-compatible model adapter and LangGraph workflows

**Files:**
- Create: `backend/src/main/java/com/example/aiproject/model/ModelConfig.java`
- Create: `backend/src/main/java/com/example/aiproject/model/OpenAiCompatibleClient.java`
- Create: `backend/src/main/java/com/example/aiproject/workflow/GenerationState.java`
- Create: `backend/src/main/java/com/example/aiproject/workflow/GenerationGraph.java`
- Create: `backend/src/main/java/com/example/aiproject/workflow/IncrementalEditGraph.java`
- Create: `backend/src/main/java/com/example/aiproject/workflow/StructuredOutputParser.java`
- Create: `backend/src/main/java/com/example/aiproject/workflow/WorkflowService.java`
- Test: `backend/src/test/java/com/example/aiproject/workflow/StructuredOutputParserTest.java`
- Test: `backend/src/test/java/com/example/aiproject/workflow/GenerationGraphTest.java`

**Interfaces:**
- `OpenAiCompatibleClient.complete(ModelConfig config, List<ChatMessage> messages)` returns `String`.
- `GenerationState` contains `projectId`, `taskId`, `currentVersion`, `requirements`, `pagePlan`, `componentPlan`, `fileManifest`, `changedFiles`, `qualityReport`, `retryCount`.
- `WorkflowService.startGeneration(UUID projectId, UUID taskId)` returns `WorkflowRunView`.

- [ ] **Step 1: Write parser tests for valid JSON, fenced JSON and malformed output**
- [ ] **Step 2: Run focused tests and verify parser failure**
- [ ] **Step 3: Implement model adapter with timeout, retry and structured response parsing**
- [ ] **Step 4: Implement graph nodes: analysis, page plan, component plan, file plan, code generation, assembly, quality and build**
- [ ] **Step 5: Implement maximum two repair rounds and terminal failure state**
- [ ] **Step 6: Run workflow tests with mocked model and Runner**
- [ ] **Step 7: Commit with message `feat: add ai generation workflows`**

### Task 5: Add quality checks, immutable versions and preview lifecycle

**Files:**
- Create: `backend/src/main/java/com/example/aiproject/quality/QualityService.java`
- Create: `backend/src/main/java/com/example/aiproject/quality/QualityReport.java`
- Create: `backend/src/main/java/com/example/aiproject/version/VersionService.java`
- Create: `backend/src/main/java/com/example/aiproject/preview/PreviewService.java`
- Create: `backend/src/main/java/com/example/aiproject/preview/PreviewController.java`
- Create: `backend/src/test/java/com/example/aiproject/version/VersionServiceTest.java`
- Test: `backend/src/test/java/com/example/aiproject/preview/PreviewServiceTest.java`

**Interfaces:**
- `VersionService.promote(Path workspace, UUID taskId)` creates an immutable successful version.
- `VersionService.restore(UUID projectId, UUID versionId)` changes only the project current-version pointer.
- `PreviewService.start(UUID projectId, UUID versionId)` returns `PreviewView`.
- `PreviewService.stop(UUID previewId)` is idempotent.

- [ ] **Step 1: Write tests proving failed builds do not change current version**
- [ ] **Step 2: Run focused tests and verify failure**
- [ ] **Step 3: Implement quality report aggregation and dependency/file limits**
- [ ] **Step 4: Implement immutable version promotion and restore**
- [ ] **Step 5: Implement Runner-backed Vite preview start/stop and port tracking**
- [ ] **Step 6: Run focused tests and verify PASS**
- [ ] **Step 7: Commit with message `feat: add quality versions and preview`**

### Task 6: Implement visual selection and incremental edits

**Files:**
- Create: `generated-template/src/__ai__/selection-runtime.ts`
- Create: `generated-template/src/__ai__/component-manifest.ts`
- Create: `backend/src/main/java/com/example/aiproject/visualedit/ElementContext.java`
- Create: `backend/src/main/java/com/example/aiproject/visualedit/SourceMapper.java`
- Create: `backend/src/main/java/com/example/aiproject/visualedit/PatchService.java`
- Create: `backend/src/main/java/com/example/aiproject/visualedit/EditTaskController.java`
- Test: `backend/src/test/java/com/example/aiproject/visualedit/SourceMapperTest.java`
- Test: `backend/src/test/java/com/example/aiproject/visualedit/PatchServiceTest.java`

**Interfaces:**
- `SourceMapper.findFiles(ElementContext context, FileManifest manifest)` returns `Set<Path>`.
- `PatchService.createPatch(EditRequest request)` returns `PatchPlan`.
- `PatchService.apply(UUID editTaskId)` creates a new version only after quality and build success.

- [ ] **Step 1: Write tests for component-to-file mapping, version conflict and patch path rejection**
- [ ] **Step 2: Run focused tests and verify failure**
- [ ] **Step 3: Add template selection runtime and stable `data-ai-component` markers**
- [ ] **Step 4: Implement `postMessage` payload validation and source mapping**
- [ ] **Step 5: Implement structured patch generation limited to the selected file set**
- [ ] **Step 6: Reuse quality/build pipeline and create successful edit versions**
- [ ] **Step 7: Run focused tests and verify PASS**
- [ ] **Step 8: Commit with message `feat: add visual incremental editing`**

### Task 7: Build the Vue control console

**Files:**
- Create: `console/src/router/index.ts`
- Create: `console/src/api/projects.ts`
- Create: `console/src/api/tasks.ts`
- Create: `console/src/api/previews.ts`
- Create: `console/src/stores/projectStore.ts`
- Create: `console/src/stores/taskStore.ts`
- Create: `console/src/views/ProjectListView.vue`
- Create: `console/src/views/ProjectWorkspaceView.vue`
- Create: `console/src/components/GenerationTimeline.vue`
- Create: `console/src/components/FileTree.vue`
- Create: `console/src/components/PreviewFrame.vue`
- Create: `console/src/components/EditPanel.vue`
- Test: `console/src/tests/taskStore.test.ts`
- Test: `console/src/tests/PreviewFrame.test.ts`

**Interfaces:**
- API clients use typed DTOs matching backend envelopes.
- `taskStore.subscribe(taskId)` consumes SSE events and updates node status.
- `PreviewFrame` emits `element-selected` with `ElementContext`.

- [ ] **Step 1: Write store and preview-message tests**
- [ ] **Step 2: Run `npm test -- --run` and verify failure**
- [ ] **Step 3: Implement typed API clients, Pinia stores and router**
- [ ] **Step 4: Implement project list and three-column workspace**
- [ ] **Step 5: Implement SSE timeline, file tree, preview iframe and edit panel**
- [ ] **Step 6: Run Vitest and build the console**
- [ ] **Step 7: Commit with message `feat: add vue control console`**

### Task 8: Add rate limiting, integration coverage and local startup documentation

**Files:**
- Create: `backend/src/main/java/com/example/aiproject/ratelimit/RateLimit.java`
- Create: `backend/src/main/java/com/example/aiproject/ratelimit/RateLimitAspect.java`
- Create: `backend/src/test/java/com/example/aiproject/ratelimit/RateLimitAspectTest.java`
- Create: `backend/src/test/java/com/example/aiproject/integration/GenerationFlowIT.java`
- Create: `scripts/start-local.ps1`
- Create: `scripts/stop-local.ps1`
- Modify: `docker-compose.yml`
- Modify: `README.md`

**Interfaces:**
- `@RateLimit(name, permits, intervalSeconds)` can annotate controller methods.
- `GenerationFlowIT` covers project creation through successful preview and an edit version.

- [ ] **Step 1: Write rate-limit and end-to-end flow tests**
- [ ] **Step 2: Run tests and verify missing infrastructure fails**
- [ ] **Step 3: Implement Redisson limiter aspect with IP, route and task keys**
- [ ] **Step 4: Add local Redis Compose service and PowerShell startup/shutdown scripts**
- [ ] **Step 5: Add integration test doubles for model and Runner**
- [ ] **Step 6: Run backend tests, console tests and a production build**
- [ ] **Step 7: Document prerequisites, model configuration, ports, recovery and troubleshooting**
- [ ] **Step 8: Commit with message `test: cover local generation flow`**

## Final Verification

Run from repository root:

```text
mvn test
cd console && npm test -- --run && npm run build
```

Then start local dependencies and run the documented smoke flow: create project, generate, build, preview, select an element, apply an edit, inspect diff, restore the previous version, stop preview.
