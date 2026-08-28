"""Preview service — spawn a ``vite preview`` per version, fail fast on port conflicts.

This is the Python port of the Java ``PreviewService`` + the Approach-A port-probe
fix we shipped earlier: before launching ``npm``, we bind a socket to the port
to make sure it's free. If something (typically an orphan vite preview from a
previous Backend JVM) is holding it, we throw ``PreviewPortInUseException`` and
return HTTP 409 to the Console — never spawning a second orphan.
"""

from __future__ import annotations

import asyncio
import os
import socket
import subprocess
import sys
from collections.abc import Callable
from pathlib import Path

from app.config import settings


class PreviewPortInUseException(RuntimeError):
    def __init__(self, port: int, owner_hint: str = "") -> None:
        self.port = port
        self.owner_hint = owner_hint
        message = (
            f"预览端口 {port} 已被占用，可能是上一轮 Backend 重启后残留的 vite preview 进程。"
            "请先杀掉占用该端口的进程再重新生成。"
        )
        if owner_hint:
            message += f" 占用进程信息：{owner_hint}。可用 `taskkill /F /PID <pid>` 或 `kill -9 <pid>` 结束。"
        else:
            message += (
                f" 提示：Windows 用 `netstat -ano | findstr :{port}` 查询 PID；"
                f"Linux/Mac 用 `lsof -i:{port}` 查询 PID。"
            )
        super().__init__(message)


PortProbe = Callable[[int], bool]


def default_port_probe(port: int) -> bool:
    """Return True if the TCP port is already in use."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
            sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 0)
            sock.bind(("127.0.0.1", port))
            return False
    except OSError:
        return True


def _find_port_owner(port: int) -> str:
    """Best-effort PID lookup for the process holding ``port``."""
    is_windows = sys.platform.startswith("win")
    try:
        if is_windows:
            cmd = "netstat -ano -p tcp"
            result = subprocess.run(
                cmd, shell=True, capture_output=True, text=True, timeout=1.5
            )
            for line in result.stdout.splitlines():
                line = line.strip()
                if f":{port} " in line and "LISTENING" in line:
                    parts = line.split()
                    if parts:
                        return f"PID {parts[-1]}"
        else:
            result = subprocess.run(
                ["lsof", "-iTCP:" + str(port), "-sTCP:LISTEN", "-F", "p"],
                capture_output=True, text=True, timeout=1.5,
            )
            for line in result.stdout.splitlines():
                line = line.strip()
                if line.startswith("p") and line[1:].isdigit():
                    return f"PID {line[1:]}"
    except Exception:
        pass
    return ""


class PreviewService:
    def __init__(
        self,
        port_probe: PortProbe | None = None,
    ) -> None:
        self._probe: PortProbe = port_probe or default_port_probe
        self._next_port = 4173
        self._processes: dict[str, asyncio.subprocess.Process] = {}
        self._previews: dict[str, dict] = {}

    @property
    def next_port(self) -> int:
        port = self._next_port
        self._next_port += 1
        return port

    async def start(self, project_id: str, version_id: str, workspace: Path) -> dict:
        """Spawn ``npm run dev`` on a free port under 4173+.

        Returns a dict view (id, project_id, version_id, port, status, url).
        """
        preview_id = os.urandom(8).hex()
        port = self.next_port
        url = f"http://127.0.0.1:{port}"

        if self._probe(port):
            owner_hint = _find_port_owner(port)
            self._previews[preview_id] = {
                "id": preview_id,
                "project_id": project_id,
                "version_id": version_id,
                "port": port,
                "status": "FAILED",
                "url": url,
            }
            raise PreviewPortInUseException(port, owner_hint)

        if not (workspace / "node_modules").is_dir():
            install = await asyncio.create_subprocess_exec(
                _npm_cmd(), "install", "--no-audit", "--no-fund",
                # 兜底镜像源：即使用户全局 npm 配置了官方源，国内网络也能在超时前装完
                "--registry", "https://registry.npmmirror.com",
                cwd=str(workspace),
                stdout=asyncio.subprocess.PIPE,
                stderr=asyncio.subprocess.STDOUT,
            )
            try:
                await asyncio.wait_for(install.wait(), timeout=300)
            except asyncio.TimeoutError:
                install.kill()
                raise RuntimeError("预览依赖安装超时")
            if install.returncode != 0:
                raise RuntimeError("预览依赖安装失败")

        process = await asyncio.create_subprocess_exec(
            _npm_cmd(), "run", "dev", "--", "--host", "127.0.0.1", "--port", str(port),
            cwd=str(workspace),
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.STDOUT,
        )
        self._processes[preview_id] = process
        view = {
            "id": preview_id,
            "project_id": project_id,
            "version_id": version_id,
            "port": port,
            "status": "RUNNING",
            "url": url,
        }
        self._previews[preview_id] = view
        return view

    async def stop(self, preview_id: str) -> None:
        view = self._previews.get(preview_id)
        if view is None or view["status"] == "STOPPED":
            return
        process = self._processes.pop(preview_id, None)
        if process is not None and process.returncode is None:
            process.terminate()
            try:
                await asyncio.wait_for(process.wait(), timeout=5)
            except asyncio.TimeoutError:
                process.kill()
        view["status"] = "STOPPED"

    async def status(self, preview_id: str) -> dict:
        view = self._previews.get(preview_id)
        if view is None:
            raise ValueError("预览不存在")
        if view["status"] == "RUNNING":
            process = self._processes.get(preview_id)
            if process is not None and process.returncode is not None:
                view["status"] = "FAILED"
        return view


def _npm_cmd() -> str:
    return "npm.cmd" if sys.platform.startswith("win") else "npm"
