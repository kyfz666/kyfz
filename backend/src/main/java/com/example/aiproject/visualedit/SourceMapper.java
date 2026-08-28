package com.example.aiproject.visualedit;

import java.nio.file.Path;
import java.util.Set;

public class SourceMapper {

    private final Path workspaceRoot;

    public SourceMapper(Path workspaceRoot) {
        this.workspaceRoot = workspaceRoot.toAbsolutePath().normalize();
    }

    public Set<Path> findFiles(ElementContext context, FileManifest manifest) {
        var files = manifest.componentFiles().get(context.componentId());
        if (files == null || files.isEmpty()) {
            throw new VisualEditException("未知组件: " + context.componentId());
        }
        return files.stream().map(path -> {
            var normalized = workspaceRoot.resolve(path).normalize();
            if (!normalized.startsWith(workspaceRoot)) {
                throw new VisualEditException("源码文件超出工作区范围");
            }
            return normalized;
        }).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public Path resolveRelative(String relativePath) {
        var normalized = workspaceRoot.resolve(Path.of(relativePath)).normalize();
        if (!normalized.startsWith(workspaceRoot)) {
            throw new VisualEditException("源码文件超出工作区范围");
        }
        return normalized;
    }

    public Path relative(Path path) {
        return workspaceRoot.relativize(path.toAbsolutePath().normalize());
    }
}
