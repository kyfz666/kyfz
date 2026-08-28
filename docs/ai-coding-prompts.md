# AI 项目生成器编码提示词

这份文件可以直接复制给负责写代码的 AI。建议每次只发送一个阶段提示词，等该阶段测试通过后再发送下一个阶段。

## 使用规则

1. 先发送“总控提示词”。
2. 按阶段 1 到阶段 8 顺序执行。
3. 每个阶段完成后，要求编码 AI 汇报修改文件、测试命令、测试结果和剩余风险。
4. 不要一次把所有阶段合并发送，否则 AI 容易提前实现未验收模块。

## 总控提示词

```text
你是本项目的主程师。请在当前仓库中实现一个本机单用户 AI 前端项目生成平台。

产品范围：
- 用户输入自然语言需求，平台生成 Vue 前端应用。
- 生成项目固定使用 Vue 3、TypeScript、Vite、Tailwind CSS、Vue Router、Pinia、ESLint 和 TypeScript strict mode。
- 数据只使用 Mock 或浏览器存储；不生成 Spring Boot 后端，不设计动态数据库。
- 平台支持项目、不可变版本、异步任务、节点级进度、本地构建、本地 Vite 预览、元素级增量修改和失败回退。
- 模型使用可配置的 OpenAI 兼容接口。
- 控制中心是 Spring Boot 3.x + Java 21 + Maven；AI 编排使用 LangChain4j 和 LangGraph4j。
- 元数据使用 SQLite + Flyway；Redis/Redisson 用于 RRateLimiter、短期锁和可选缓存。
- Runner 是独立本地进程，只能执行固定白名单操作；不得执行 AI 返回的任意 Shell。
- 控制台使用 Vue 3 + TypeScript + Vite + Tailwind CSS + Pinia；任务进度使用 SSE。

必须遵守：
- 默认只监听 127.0.0.1。
- 文件访问必须限制在项目工作区，拒绝路径穿越。
- npm 依赖必须有白名单；限制文件数、文件大小、Token、构建时间和重试次数。
- 每次成功生成或修改都创建新的不可变版本；失败不得覆盖最近 READY 版本。
- 构建错误最多自动修复两轮；不得产生无限重试或无限工作流循环。
- API Key 不得写入业务数据库明文。
- 不要实现登录、多租户、计费、云端部署、Kubernetes、多人协作或完整拖拽编辑器。

工作方式：
1. 先检查当前目录、README、AGENTS.md 和已有代码，再开始改动。
2. 严格只实现我当前消息指定的阶段，不提前实现后续阶段。
3. 采用测试驱动：先写针对当前阶段的失败测试，再写最小实现，再运行测试。
4. 不要为了“以后可能用到”添加依赖、抽象、兼容层或额外功能。
5. 所有公共接口、状态枚举、错误类型和 DTO 命名保持稳定，并在阶段报告中列出。
6. 完成后运行当前阶段的全部测试和构建命令，报告真实输出；不要声称未运行的测试通过。
7. 不要提交密钥、真实 API 地址、生成产物或临时工作区。
```

## 阶段 1：工程骨架

```text
只实现阶段 1：创建可启动的多模块工程骨架。

创建：
- 根 Maven 工程和 backend、runner 模块。
- console 的 Vue 3 + TypeScript + Vite + Tailwind CSS 骨架。
- generated-template 的固定 Vue 模板骨架。
- BackendApplication、RunnerApplication 和控制台入口。
- Java 21 编译配置、基础 application.yml、测试 profile 和 README 启动说明。

约束：
- 依赖只使用项目总控提示词允许的技术。
- 暂时不要实现数据库表、AI、Runner 命令、预览或业务页面。
- 写 ArchitectureSmokeTest，验证后端测试上下文能够启动。

验收：
- mvn test 通过。
- console 可以 npm run build。
- generated-template 可以 npm install 和 npm run build。
- 汇报创建的文件、命令和真实结果。
```

## 阶段 2：项目、版本与任务

```text
只实现阶段 2：项目、版本和任务的持久化与 REST API。

实现：
- Flyway SQLite 初始迁移，创建 projects、project_versions、generation_tasks、workflow_runs、workflow_events、file_manifests、patch_records、quality_reports、preview_instances、model_configs 表。
- Project、ProjectVersion、GenerationTask 领域对象和 JDBC 仓储。
- ProjectService.create/list/get/delete。
- TaskState：QUEUED、RUNNING、WAITING_RETRY、SUCCEEDED、FAILED、CANCELED。
- TaskService.createGenerationTask、get、cancel、retry。
- 统一 JSON 响应和 VALIDATION_ERROR 错误映射。

测试先行：
- 空项目名被拒绝。
- 新项目初始状态为 DRAFT。
- 合法任务状态迁移成功。
- 非法状态迁移被拒绝。
- Flyway 能在临时 SQLite 数据库完成迁移。

暂时不要接入 AI、Runner、Redis 限流或 Vue 业务页面。
运行 mvn -pl backend test，并报告真实结果。
```

## 阶段 3：安全本地 Runner

```text
只实现阶段 3：独立本地 Runner 和控制中心可调用的 Runner 协议。

实现固定类型：
- INIT
- WRITE_FILES
- CHECK
- BUILD
- START_PREVIEW
- STOP_PREVIEW
- READ_LOGS

实现接口：
- ProcessExecutor.execute(RunnerOperation operation, Path workspace, Duration timeout): RunnerResult
- WorkspaceGuard.resolve(Path projectRoot, String relativePath): Path

安全要求：
- 路径规范化后必须仍在项目工作区内。
- 不接受命令字符串，只能由 RunnerOperation 映射到固定命令。
- 子进程使用 Java 21 虚拟线程执行，超时后终止并收集退出码和日志。
- Runner 默认监听 127.0.0.1。

测试：
- ../outside、绝对路径和编码绕过路径全部拒绝。
- 未知操作全部拒绝。
- 合法操作生成预期 RunnerResult。
- 超时会终止进程。
- 日志长度受到上限控制。

暂时不要接入 LangGraph 工作流或控制台。运行 mvn -pl runner test。
```

## 阶段 4：模型适配与首次生成工作流

```text
只实现阶段 4：OpenAI 兼容模型适配和 LangGraph4j 首次生成图。

实现：
- ModelConfig 和 OpenAiCompatibleClient.complete(ModelConfig, List<ChatMessage>): String。
- 使用环境变量读取 API Key，不将 Key 写入 SQLite。
- GenerationState 字段：projectId、taskId、currentVersion、requirements、pagePlan、componentPlan、fileManifest、changedFiles、qualityReport、retryCount。
- LangGraph 节点：需求分析、页面规划、组件/交互规划、文件生成计划、代码生成、项目组装、质量检查、构建、创建版本、启动预览。
- 结构化 JSON 输出解析，兼容 fenced JSON，但拒绝无法解析的结果。
- 模型网络错误使用有限次指数退避；构建失败最多自动修复两轮。

要求：
- AI 只能产生结构化文件计划、文件内容和补丁，不得产生 Shell 命令。
- 文件生成必须使用 generated-template 的目录和依赖白名单。
- 节点状态、输入摘要、输出引用、当前节点和 retryCount 必须可持久化。

测试：
- 有效 JSON、fenced JSON 和错误 JSON 解析测试。
- 使用 Mock 模型验证节点顺序和终止状态。
- 验证两轮修复后仍失败会结束任务。
- 不要在本阶段实现真实 UI。
```

## 阶段 5：质量、版本和本地预览

```text
只实现阶段 5：质量检查、不可变版本和 Vite 本地预览。

实现：
- QualityService 聚合 TypeScript、ESLint、依赖白名单和 Vite build 结果。
- VersionService.promote(Path workspace, UUID taskId): immutable version。
- VersionService.restore(UUID projectId, UUID versionId)：只切换当前版本指针。
- PreviewService.start(UUID projectId, UUID versionId): PreviewView。
- PreviewService.stop(UUID previewId)：幂等。
- Runner-backed 端口分配、启动、停止、状态查询和日志查询。

硬性行为：
- 只有构建成功才能 promote。
- 构建失败不能改变项目当前 READY 版本。
- 预览只监听 127.0.0.1，并设置端口和进程上限。

测试：
- 构建失败保留旧版本。
- 成功构建生成新版本。
- restore 不复制或修改旧快照。
- stop 重复调用不会报错。
- 预览启动和退出状态正确记录。
```

## 阶段 6：元素级增量修改

```text
只实现阶段 6：预览元素选取、源码映射和安全增量补丁。

模板侧实现：
- selection-runtime.ts：悬停边框、点击拦截、postMessage。
- component-manifest.ts 和 file-manifest.json：组件标识到源码文件、导出名、选择器和可编辑字段的映射。
- 组件根节点统一使用 data-ai-component。

后端实现：
- ElementContext、SourceMapper.findFiles(ElementContext, FileManifest): Set<Path>。
- PatchService.createPatch(EditRequest): PatchPlan。
- PatchService.apply(UUID editTaskId)：通过质量检查和构建后创建新版本。
- 版本号冲突返回 VERSION_CONFLICT。

消息必须包含并校验 projectId、versionId、route、componentId、domPath、elementTag、visibleText、attributes 和 boundingRect。

测试：
- 组件标识映射到正确文件。
- 未知组件、越权文件和路径穿越被拒绝。
- 版本冲突不应用补丁。
- 补丁只允许修改筛选出的最小文件集合。
- 构建失败时原版本可继续预览。
```

## 阶段 7：Vue 控制台

```text
只实现阶段 7：Vue 控制台业务界面。

实现页面：
- ProjectListView：项目列表、新建、打开、删除。
- ProjectWorkspaceView：左文件/版本、中预览 iframe、右 AI 对话和结果的三栏布局。
- GenerationTimeline：LangGraph 节点状态、耗时、错误、重试。
- FileTree：版本文件树和只读文件查看。
- PreviewFrame：iframe、postMessage 校验和 element-selected 事件。
- EditPanel：元素上下文、修改要求、Diff 和应用按钮。

实现：
- typed API clients matching backend response envelopes。
- Pinia projectStore 和 taskStore。
- taskStore.subscribe(taskId) 消费 SSE 并更新节点状态。
- 路由、加载态、空态、错误态和取消/重试操作。

测试：
- store 状态变更测试。
- SSE 事件顺序和断线重连测试。
- PreviewFrame 拒绝错误来源和错误版本消息。
- 组件基础交互测试。

不要添加登录页、设计器或远程部署页面。运行 npm test -- --run 和 npm run build。
```

## 阶段 8：限流、集成测试与本地交付

```text
只实现阶段 8：稳定性和本机交付，不新增产品功能。

实现：
- @RateLimit(name, permits, intervalSeconds)。
- RateLimitAspect 使用 Redisson RRateLimiter，按 IP、路由和任务类型生成键。
- 任务取消、超时、重试、断点恢复和临时工作区清理。
- docker-compose.yml 提供本地 Redis。
- scripts/start-local.ps1 和 scripts/stop-local.ps1。
- README 写明 Java 21、Node.js、Redis、模型环境变量、端口、启动、恢复和排错。

集成验收必须覆盖：
创建项目 → 输入需求 → 生成 → 构建 → 预览 → 点击元素 → 提交修改 → 新版本构建 → 查看 Diff → 恢复旧版本 → 停止预览。

运行：
- mvn test
- cd console && npm test -- --run
- cd console && npm run build

只报告真实测试结果，不得掩盖失败或把未运行的命令标记为通过。
```

## 阶段交接模板

```text
阶段已完成，请按以下格式汇报：

1. 本阶段目标：
2. 创建/修改的文件：
3. 新增的公共接口、DTO 和状态：
4. 运行的测试命令：
5. 实际测试结果：
6. 尚未解决的问题：
7. 是否可以进入下一阶段：是/否
```
