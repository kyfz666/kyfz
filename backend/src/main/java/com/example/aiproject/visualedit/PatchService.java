package com.example.aiproject.visualedit;

import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.quality.QualityService;
import com.example.aiproject.version.ProjectVersion;
import com.example.aiproject.version.VersionRepository;
import com.example.aiproject.version.VersionService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PatchService {

    private final ProjectRepository projectRepository;
    private final SourceMapper sourceMapper;
    private final FileManifest fileManifest;
    private final QualityService qualityService;
    private final VersionRepository versionRepository;
    private final VersionService versionService;
    private final Map<UUID, PatchPlan> plans = new ConcurrentHashMap<>();

    public PatchService(ProjectRepository projectRepository, SourceMapper sourceMapper, FileManifest fileManifest,
                        QualityService qualityService, VersionRepository versionRepository) {
        this(projectRepository, sourceMapper, fileManifest, qualityService, versionRepository, null);
    }

    @Autowired
    public PatchService(ProjectRepository projectRepository, SourceMapper sourceMapper, FileManifest fileManifest,
                        QualityService qualityService, VersionRepository versionRepository, VersionService versionService) {
        this.projectRepository = projectRepository;
        this.sourceMapper = sourceMapper;
        this.fileManifest = fileManifest;
        this.qualityService = qualityService;
        this.versionRepository = versionRepository;
        this.versionService = versionService;
    }

    public PatchPlan createPatch(EditRequest request) {
        var project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new VisualEditException("项目不存在"));
        if (!request.versionId().equals(project.currentVersionId())) {
            throw new VersionConflictException();
        }
        var allowedFiles = sourceMapper.findFiles(request.context(), fileManifest);
        var changes = request.fileChanges().entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                entry -> {
                    var path = sourceMapper.resolveRelative(entry.getKey());
                    if (!allowedFiles.contains(path)) {
                        throw new VisualEditException("补丁包含未授权文件");
                    }
                    return path;
                }, Map.Entry::getValue));
        var plan = new PatchPlan(UUID.randomUUID(), request.projectId(), request.versionId(), allowedFiles,
                changes, request.requirement());
        plans.put(plan.editTaskId(), plan);
        return plan;
    }

    public boolean apply(UUID editTaskId) {
        var plan = plans.get(editTaskId);
        if (plan == null) {
            throw new VisualEditException("补丁任务不存在");
        }
        var version = versionRepository.findById(plan.versionId())
                .orElseThrow(() -> new VisualEditException("版本不存在"));
        try {
            var workspace = Files.createTempDirectory("edit-workspace-");
            copyDirectory(version.workspacePath(), workspace);
            plan.changes().forEach((path, content) -> {
                try {
                    Files.writeString(workspace.resolve(sourceMapper.relative(path)), content);
                } catch (IOException exception) {
                    throw new PatchCopyException(exception);
                }
            });
            if (!qualityService.buildPassed(workspace) || versionService == null
                    || versionService.promoteWorkspace(workspace, plan.projectId()).isEmpty()) {
                return false;
            }
            return true;
        } catch (IOException exception) {
            throw new VisualEditException("应用补丁失败");
        }
    }

    public PatchPlan getPlan(UUID editTaskId) {
        var plan = plans.get(editTaskId);
        if (plan == null) {
            throw new VisualEditException("补丁任务不存在");
        }
        return plan;
    }

    private void copyDirectory(Path source, Path target) throws IOException {
        try (var paths = Files.walk(source)) {
            paths.forEach(path -> {
                try {
                    var destination = target.resolve(source.relativize(path));
                    if (Files.isDirectory(path)) Files.createDirectories(destination);
                    else Files.copy(path, destination);
                } catch (IOException exception) {
                    throw new PatchCopyException(exception);
                }
            });
        } catch (PatchCopyException exception) {
            throw exception.cause;
        }
    }

    private static final class PatchCopyException extends RuntimeException {
        private final IOException cause;
        private PatchCopyException(IOException cause) { this.cause = cause; }
    }
}
