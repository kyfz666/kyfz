package com.example.aiproject.preview;

import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class LocalPreviewProcess implements PreviewProcess {

    private final Map<UUID, Process> processes = new ConcurrentHashMap<>();

    @Override
    public void start(UUID previewId, Path workspace, int port) {
        try {
            var npm = System.getProperty("os.name").toLowerCase().contains("win") ? "npm.cmd" : "npm";
            if (!java.nio.file.Files.isDirectory(workspace.resolve("node_modules"))) {
                var install = new ProcessBuilder(npm, "install", "--no-audit", "--no-fund")
                        .directory(workspace.toFile())
                        .redirectErrorStream(true)
                        .start();
                if (!install.waitFor(120, TimeUnit.SECONDS)) {
                    install.destroyForcibly();
                    throw new IllegalStateException("预览依赖安装超时");
                }
                if (install.exitValue() != 0) {
                    throw new IllegalStateException("预览依赖安装失败");
                }
            }
            var process = new ProcessBuilder(npm, "run", "dev", "--", "--host", "127.0.0.1", "--port", Integer.toString(port))
                    .directory(workspace.toFile())
                    .redirectErrorStream(true)
                    .start();
            processes.put(previewId, process);
        } catch (Exception exception) {
            throw new IllegalStateException("预览启动失败", exception);
        }
    }

    @Override
    public void stop(UUID previewId) {
        var process = processes.remove(previewId);
        if (process != null && process.isAlive()) {
            process.destroy();
        }
    }

    @Override
    public boolean isAlive(UUID previewId) {
        var process = processes.get(previewId);
        return process != null && process.isAlive();
    }
}
