package com.example.aiproject.version;

import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.quality.QualityService;
import com.example.aiproject.task.Task;
import com.example.aiproject.task.TaskRepository;
import com.example.aiproject.task.TaskState;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionServiceTest {

    @Test
    void failedBuildDoesNotCreateVersion() throws Exception {
        var taskId = UUID.randomUUID();
        var projectId = UUID.randomUUID();
        var taskRepository = new FakeTaskRepository(new Task(taskId, projectId, TaskState.RUNNING, 0, null,
                Instant.now(), Instant.now()));
        var versionRepository = new FakeVersionRepository();
        var projectRepository = mock(ProjectRepository.class);
        var qualityService = new QualityService() {
            @Override
            public boolean buildPassed(java.nio.file.Path workspace) {
                return false;
            }
        };
        var service = new VersionService(taskRepository, versionRepository, projectRepository, qualityService,
                Files.createTempDirectory("versions-") );

        assertThat(service.promote(Files.createTempDirectory("workspace-"), taskId)).isEmpty();
        assertThat(versionRepository.saved).isFalse();
    }

    @Test
    void successfulBuildCreatesCopiedImmutableVersionAndRestoreOnlyChangesPointer() throws Exception {
        var taskId = UUID.randomUUID();
        var projectId = UUID.randomUUID();
        var taskRepository = new FakeTaskRepository(new Task(taskId, projectId, TaskState.RUNNING, 0, null,
                Instant.now(), Instant.now()));
        var versionRepository = new FakeVersionRepository();
        var projectRepository = mock(ProjectRepository.class);
        var qualityService = new QualityService() {
            @Override
            public boolean buildPassed(java.nio.file.Path workspace) {
                return true;
            }
        };
        var versionRoot = Files.createTempDirectory("versions-");
        var workspace = Files.createTempDirectory("workspace-");
        Files.writeString(workspace.resolve("App.vue"), "before");
        var service = new VersionService(taskRepository, versionRepository, projectRepository, qualityService, versionRoot);

        var promoted = service.promote(workspace, taskId).orElseThrow();
        Files.writeString(workspace.resolve("App.vue"), "after");

        assertThat(Files.readString(promoted.workspacePath().resolve("App.vue"))).isEqualTo("before");
        org.mockito.Mockito.clearInvocations(projectRepository);
        service.restore(projectId, promoted.id());
        org.mockito.Mockito.verify(projectRepository).updateCurrentVersion(projectId, promoted.id());
    }

    private static final class FakeTaskRepository implements TaskRepository {
        private final Task task;
        private FakeTaskRepository(Task task) { this.task = task; }
        @Override public Task save(Task value) { return value; }
        @Override public java.util.Optional<Task> findById(UUID id) { return java.util.Optional.of(task); }
    }

    private static final class FakeVersionRepository implements VersionRepository {
        private boolean saved;
        @Override public ProjectVersion save(ProjectVersion version) { saved = true; return version; }
        @Override public int nextVersionNumber(UUID projectId) { return 1; }
        @Override public java.util.Optional<ProjectVersion> findById(UUID id) { return java.util.Optional.empty(); }
        @Override public java.util.List<ProjectVersion> findByProjectId(UUID projectId) { return java.util.List.of(); }
    }
}
