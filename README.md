# AI Project Generator

本仓库当前包含阶段 1–8 的本机单用户平台骨架：Spring Boot 控制中心、独立 Runner、Vue 控制台、固定 Vue 生成模板、SQLite/Flyway、受限工作流、预览和增量编辑协议。

## 环境

- Java 21
- Maven 3.9+
- Node.js 20+
- Docker Desktop（仅启用 Redis 限流时需要）

模型 API Key 只从环境变量读取，例如 `OPENAI_API_KEY`；不会写入业务数据库。

## 启动

```text
mvn spring-boot:run -pl backend
mvn spring-boot:run -pl runner
cd console && npm install && npm run dev
```

控制中心和 Runner 默认仅监听 `127.0.0.1`。

## 本机启停

先在 `console` 和 `generated-template` 目录安装依赖，再运行：

```powershell
.\scripts\start-local.ps1
.\scripts\stop-local.ps1
```

启用 Redis 限流时，将 `backend/src/main/resources/application.yml` 的 `redis.enabled` 设为 `true`。

SQLite 数据库位于 `backend/data/ai-project-generator.db`，服务启动时会自动执行 Flyway 迁移。版本快照保存在本地 `versions` 目录；失败任务不会覆盖最近成功版本。

## 构建

```text
mvn test
cd console && npm install && npm run build
cd generated-template && npm install && npm run build
```
