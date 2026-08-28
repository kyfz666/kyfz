# AI 项目生成器设计

日期：2026-08-27

## 1. 目标与范围

构建一个可在本机稳定运行的单用户 AI 前端项目生成平台。用户输入自然语言需求后，平台使用 OpenAI 兼容接口完成需求分析、页面规划、Vue 代码生成、质量检查、构建和本地预览；用户可以在预览中点击元素并通过自然语言发起增量修改。

本期固定生成技术栈：Vue 3、TypeScript、Vite、Tailwind CSS、Vue Router、Pinia、ESLint 和 TypeScript strict mode。生成内容仅为前端应用，数据使用 Mock 或浏览器存储。

本期不包含用户系统、多租户、动态生成后端、动态数据库、云端发布、Kubernetes、在线协作和完整拖拽式编辑器。

## 2. 运行架构

采用模块化单体加独立本地 Runner：

```text
Vue 控制台 ← REST/SSE → Spring Boot 控制中心 ← 本地协议 → 独立 Runner
                                                               ↓
                                                     Vue 项目工作区/Vite 预览
```

控制中心负责项目、版本、任务、AI 编排、质量结果和预览生命周期。Runner 负责文件写入、受控依赖检查、构建以及 Vite 预览子进程。控制中心不直接执行任意 Shell；Runner 只接受预定义操作。

本机服务默认监听 `127.0.0.1`。SQLite 保存业务元数据，文件系统保存源文件快照、补丁和日志，Redis 保存限流计数、短期任务锁和可选缓存。Redis 使用 `RRateLimiter` 与 Spring AOP 实现接口、任务类型和 IP 维度限流。

## 3. 控制中心模块

- `project`：项目、版本、生成配置和当前状态。
- `task`：任务排队、状态、进度、取消、重试和日志摘要。
- `workflow`：LangGraph4j 生成图和增量编辑图。
- `model`：LangChain4j OpenAI 兼容模型适配、超时、重试和 Token 统计。
- `generator`：文件计划、固定模板合并、补丁应用和文件安全校验。
- `quality`：TypeScript、ESLint、依赖白名单、Vite 构建和报告归档。
- `preview`：端口分配、预览进程启停、状态和日志。
- `visualedit`：DOM 元素、组件标识、源码映射和增量编辑。
- `ratelimit`：Redis 限流注解和 Spring AOP 切面。
- `runnergateway`：Runner 协议客户端和任务结果处理。

## 4. 数据模型与状态

核心表：`projects`、`project_versions`、`generation_tasks`、`workflow_runs`、`workflow_events`、`file_manifests`、`patch_records`、`quality_reports`、`preview_instances` 和 `model_configs`。

项目状态：

```text
DRAFT → GENERATING → READY → EDITING → BUILDING → READY
                                      ↘ FAILED
```

任务状态：

```text
QUEUED → RUNNING → SUCCEEDED
            ├────→ WAITING_RETRY → RUNNING
            ├────→ FAILED
            └────→ CANCELED
```

每次成功生成或增量修改都创建不可变版本。失败任务写入临时工作区和诊断信息，但不覆盖最近的 `READY` 版本。工作流保存节点级状态、输入摘要、输出引用、当前节点和重试次数，服务重启后可恢复或从最近节点重试。

## 5. AI 工作流

首次生成图：

```text
需求接收 → 需求分析 → 页面规划 → 组件/交互规划 → 文件生成计划
→ 代码生成 → 项目组装 → 类型检查/Lint → Vite 构建
→ 创建版本 → 启动预览
```

增量编辑图：

```text
读取元素上下文 → 映射 Vue 组件和源码 → 筛选最小文件集合
→ 生成修改计划 → 生成受限补丁 → 临时应用
→ 类型检查/构建 → 成功创建新版本，失败保留原版本
```

AI 只能返回结构化文件计划、文件内容或受限补丁，不能返回任意 Shell 命令。构建错误最多触发两轮自动修复；仍失败则结束任务并等待用户修改需求。

## 6. 控制台与预览

控制台包含项目列表、项目工作区、生成时间线、文件树、版本列表、预览和 AI 修改面板。工作区采用左侧文件/版本、中间 iframe 预览、右侧对话和结果的三栏布局。

生成组件根节点带有稳定的 `data-ai-component` 标识，并生成 `file-manifest.json`，维护组件标识到源码文件、导出名、模板选择器和可编辑字段的映射。预览运行时在悬停时显示边框，点击后通过 `window.postMessage` 向控制台发送项目、版本、路由、组件标识、DOM 路径、标签、可见文本、属性和边界信息。控制台校验来源、项目 ID 和版本号。

## 7. API 与 Runner 协议

项目和版本 API：

```text
GET/POST /api/projects
GET/DELETE /api/projects/{projectId}
GET /api/projects/{projectId}/versions
POST /api/projects/{projectId}/versions/{versionId}/restore
```

任务 API：

```text
POST /api/projects/{projectId}/generation-tasks
GET /api/tasks/{taskId}
POST /api/tasks/{taskId}/cancel
POST /api/tasks/{taskId}/retry
GET /api/tasks/{taskId}/events
```

预览和增量编辑 API：

```text
POST/DELETE /api/projects/{projectId}/previews
GET /api/projects/{projectId}/previews/{previewId}/status
POST /api/projects/{projectId}/edit-tasks
GET /api/edit-tasks/{taskId}/diff
POST /api/edit-tasks/{taskId}/apply
```

任务进度通过 SSE 推送。编辑请求必须携带当前版本号，版本冲突时拒绝应用。

Runner 请求只包含任务 ID、项目 ID、版本 ID、预定义操作、工作区和超时时间；结果包含状态、退出码、日志、产物和耗时。允许的操作限于初始化、写文件、依赖检查、类型检查、Lint、构建、启动预览、停止预览和获取日志。

## 8. 安全与可靠性

- 只允许访问项目工作区，拒绝路径穿越。
- 依赖使用固定白名单，限制文件数量、文件大小、Token、构建时间和重试次数。
- Runner 子进程超时后终止，不影响旧版本。
- API Key 不写入业务明文表，使用本机配置或系统凭据。
- 预览进程使用独立目录和端口，仅绑定本机。
- 统一错误类型包括模型、工作流、文件安全、依赖、质量、构建、Runner、预览、限流和版本冲突。

## 9. 仓库结构

```text
ai-project-generator/
├─ backend/              # Spring Boot 控制中心
├─ runner/               # 独立本地执行器
├─ console/              # Vue 控制台
├─ generated-template/   # 固定 Vue 生成模板
├─ docs/
├─ scripts/
├─ docker-compose.yml    # 本地 Redis 等基础服务
├─ pom.xml
└─ README.md
```

## 10. 开发阶段

1. 工程骨架：多模块 Maven、Vue 控制台、Runner、SQLite/Flyway、Redis、本地启动脚本。
2. 项目与任务：项目 CRUD、版本、任务状态机、SSE、文件树和日志。
3. 首次生成：OpenAI 兼容模型、LangGraph4j、固定模板、文件计划、质量检查和构建。
4. 本地预览：Vite 进程管理、端口、状态、日志和 iframe。
5. 元素级编辑：组件标识、`postMessage`、源码映射、补丁、Diff、版本回退。
6. 稳定性：限流、取消、超时、断点恢复、工作区清理、测试和故障文档。

## 11. 验收标准

输入一个包含首页、登录页和仪表盘的前端需求后，平台能够完成需求分析、页面规划、代码生成、构建和本地预览；用户点击仪表盘卡片并提交颜色和数据展示修改后，系统只修改相关组件，构建成功后创建新版本，并支持查看 Diff、切换旧版本和重启预览。任何模型、构建或 Runner 失败都不能破坏旧版本。
