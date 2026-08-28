package com.example.aiproject.version;

import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.quality.QualityService;
import com.example.aiproject.task.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class VersionService {

    private final TaskRepository taskRepository;
    private final VersionRepository versionRepository;
    private final ProjectRepository projectRepository;
    private final QualityService qualityService;
    private final Path versionsRoot;

    @Autowired
    public VersionService(TaskRepository taskRepository, VersionRepository versionRepository,
                          ProjectRepository projectRepository, QualityService qualityService) {
        this(taskRepository, versionRepository, projectRepository, qualityService, Path.of("./versions"));
    }

    public VersionService(TaskRepository taskRepository, VersionRepository versionRepository,
                          ProjectRepository projectRepository, QualityService qualityService, Path versionsRoot) {
        this.taskRepository = taskRepository;
        this.versionRepository = versionRepository;
        this.projectRepository = projectRepository;
        this.qualityService = qualityService;
        this.versionsRoot = versionsRoot.toAbsolutePath().normalize();
    }

    public Optional<ProjectVersion> promote(Path workspace, UUID taskId) {
        if (!qualityService.buildPassed(workspace)) {
            return Optional.empty();
        }
        var task = taskRepository.findById(taskId).orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        return promoteWorkspace(workspace, task.projectId());
    }

    public Optional<ProjectVersion> promoteWorkspace(Path workspace, UUID projectId) {
        if (!qualityService.buildPassed(workspace)) {
            return Optional.empty();
        }
        var versionNumber = versionRepository.nextVersionNumber(projectId);
        var snapshot = versionsRoot.resolve(projectId.toString()).resolve("v" + versionNumber + "-" + UUID.randomUUID());
        try {
            copyDirectory(workspace, snapshot);
        } catch (IOException exception) {
            throw new IllegalStateException("创建版本快照失败", exception);
        }
        var version = new ProjectVersion(UUID.randomUUID(), projectId, versionNumber, VersionStatus.READY,
                snapshot, Instant.now());
        versionRepository.save(version);
        projectRepository.updateCurrentVersion(projectId, version.id());
        return Optional.of(version);
    }

    public void restore(UUID projectId, UUID versionId) {
        projectRepository.updateCurrentVersion(projectId, versionId);
    }

    private void copyDirectory(Path source, Path target) throws IOException {
        Files.createDirectories(target);
        try (var paths = Files.walk(source)) {
            paths.forEach(path -> {
                try {
                    var destination = target.resolve(source.relativize(path));
                    if (Files.isDirectory(path)) {
                        Files.createDirectories(destination);
                    } else {
                        Files.copy(path, destination);
                    }
                } catch (IOException exception) {
                    throw new SnapshotCopyException(exception);
                }
            });
        } catch (SnapshotCopyException exception) {
            throw exception.cause;
        }
    }

    private static final class SnapshotCopyException extends RuntimeException {
        private final IOException cause;
        private SnapshotCopyException(IOException cause) { this.cause = cause; }
    }
}
