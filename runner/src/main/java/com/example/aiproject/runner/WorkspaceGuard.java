package com.example.aiproject.runner;

import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

@Component
public class WorkspaceGuard {

    public Path resolve(Path projectRoot, String relativePath) {
        if (projectRoot == null || relativePath == null || relativePath.indexOf('\0') >= 0) {
            throw new WorkspaceSecurityException("无效的工作区路径");
        }
        var decoded = URLDecoder.decode(relativePath, StandardCharsets.UTF_8);
        var root = projectRoot.toAbsolutePath().normalize();
        var candidate = Path.of(decoded);
        if (candidate.isAbsolute()) {
            throw new WorkspaceSecurityException("不允许绝对路径");
        }
        var resolved = root.resolve(candidate).normalize();
        if (!resolved.startsWith(root)) {
            throw new WorkspaceSecurityException("路径超出工作区范围");
        }
        return resolved;
    }
}
