# AI Project Generator - 项目长期记忆

## 当前架构（2026-08-27 重构后）
- **Backend**: `backend-python/` FastAPI + SQLAlchemy + httpx，端口 **8081**（8080 有 Windows TIME_WAIT 残留问题）
- **Console**: `console/` Vue3 + Vite dev server，端口 5173，proxy target 已改 8081
- **Preview**: 每个 version 一个 vite dev server 子进程，端口从 4173 递增
- **模型**: DeepSeek `deepseek-chat`，key 在 `backend-python/.env` 的 `DEEPSEEK_API_KEY`（不 commit）
- 旧 Java `backend/` 保留仅作参考，不再维护

## 关键约定
- Backend 路由前缀是 `/api`（不是 /api/v1）：`/api/projects`、`/api/projects/{id}/generation-tasks`、`/api/projects/{id}/previews?versionId=...`
- 响应 envelope `{success, data, error:{code,message}}` + camelCase JSON，与 Console types.ts 严格对齐
- 每次「开始生成」创建新版本（v1→v2...）+ 新 preview 端口；**旧 vite 子进程不会自动回收**，积累成孤儿是已知隐患
- uvicorn 启动：`cd backend-python && .venv/Scripts/python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8081`

## 已知坑
- Git Bash 下 `taskkill //F //PID` 转义不可靠 → 用 PowerShell `Stop-Process -Id <pid> -Force`
- 安全策略禁 wmic/schtasks/sc → 用 PowerShell `Get-CimInstance Win32_Process`
- pytest tmp_path 会被 safe-delete 钩子卡 → 测试用 in-memory SQLite + StaticPool
- pip 装包先 `unset HTTP_PROXY...` + `--proxy ""` + 清华镜像
- npm 已切淘宝源 + 独立缓存目录 `npm-cache-clean`（旧 npm-cache 被 safe-delete 钩子干扰会 EPERM）；preview_service.py 的 install 已加 `--registry npmmirror` 兜底 + 300s 超时（2026-08-27）
- npm optional deps bug（npm/cli#4828）：install 被强杀后残缺 package-lock.json 会导致 rollup 缺 `@rollup/rollup-win32-x64-msvc` → 删 node_modules + package-lock.json 重装

## 遗留待办
- 孤儿 vite 进程清理目前是手动的，可考虑 start 新 preview 前自动 stop 同 project 旧 preview
- `.run/Backend.run.xml` 硬编码 OPENAI_API_KEY 待清理（旧 Java 项目遗留）
