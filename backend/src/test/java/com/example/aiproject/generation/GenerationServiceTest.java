package com.example.aiproject.generation;

import com.example.aiproject.model.ChatMessage;
import com.example.aiproject.model.ModelConfig;
import com.example.aiproject.model.ModelException;
import com.example.aiproject.model.OpenAiCompatibleClient;
import com.example.aiproject.project.Project;
import com.example.aiproject.project.ProjectStatus;
import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.quality.QualityService;
import com.example.aiproject.task.Task;
import com.example.aiproject.task.TaskRepository;
import com.example.aiproject.task.TaskState;
import com.example.aiproject.task.TaskEventService;
import com.example.aiproject.version.ProjectVersion;
import com.example.aiproject.version.VersionRepository;
import com.example.aiproject.version.VersionService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GenerationServiceTest {

    @Test
    void mockGenerationCreatesReadyVersionAndSucceedsTask() throws Exception {
        var taskId = UUID.randomUUID();
        var projectId = UUID.randomUUID();
        var taskRepository = new TaskRepositoryStub(new Task(taskId, projectId, TaskState.QUEUED, 0, null,
                Instant.now(), Instant.now()));
        var versionRepository = new VersionRepositoryStub();
        var projectRepository = new ProjectRepositoryStub(new Project(projectId, "Test project", "Generate an app",
                ProjectStatus.DRAFT, null, Instant.now(), Instant.now()));
        var versionService = new VersionService(taskRepository, versionRepository, projectRepository,
                new QualityService(), Files.createTempDirectory("versions-"));
        var templateRoot = Files.createTempDirectory("template-");
        Files.createDirectories(templateRoot.resolve("src"));
        Files.writeString(templateRoot.resolve("package.json"), "{\"name\":\"generated-app\",\"scripts\":{\"build\":\"node --version\"}}");
        Files.writeString(templateRoot.resolve("src/App.vue"), "<template><p>template</p></template>");
        var modelClient = new OpenAiCompatibleClient() {
            @Override
            public String complete(ModelConfig config, java.util.List<ChatMessage> messages) {
                return "<template><p>model-generated</p></template>";
            }
        };
        var service = new GenerationService(taskRepository, projectRepository, new TaskEventService(), versionService,
                modelClient, new ModelConfig("https://example.test/v1", "test-model", "TEST_API_KEY"), templateRoot);

        service.generate(projectId, taskId);

        assertThat(taskRepository.task.state()).isEqualTo(TaskState.SUCCEEDED);
        assertThat(versionRepository.version).isNotNull();
        assertThat(Files.readString(versionRepository.version.workspacePath().resolve("src/App.vue")))
                .contains("model-generated");
    }

    @Test
    void modelFailureIsSavedOnTheTask() throws Exception {
        var taskId = UUID.randomUUID();
        var projectId = UUID.randomUUID();
        var taskRepository = new TaskRepositoryStub(new Task(taskId, projectId, TaskState.QUEUED, 0, null,
                Instant.now(), Instant.now()));
        var projectRepository = new ProjectRepositoryStub(new Project(projectId, "Test project", "Generate an app",
                ProjectStatus.DRAFT, null, Instant.now(), Instant.now()));
        var versionService = new VersionService(taskRepository, new VersionRepositoryStub(), projectRepository,
                new QualityService(), Files.createTempDirectory("versions-"));
        var modelClient = new OpenAiCompatibleClient() {
            @Override
            public String complete(ModelConfig config, java.util.List<ChatMessage> messages) {
                throw new ModelException("Model API Key is not configured");
            }
        };
        var service = new GenerationService(taskRepository, projectRepository, new TaskEventService(), versionService,
                modelClient, new ModelConfig("https://example.test/v1", "test-model", "TEST_API_KEY"),
                Files.createTempDirectory("template-"));

        service.generate(projectId, taskId);

        assertThat(taskRepository.task.state()).isEqualTo(TaskState.FAILED);
        assertThat(taskRepository.task.errorMessage()).isEqualTo("Model API Key is not configured");
    }

    private static final class TaskRepositoryStub implements TaskRepository {
        private Task task;
        private TaskRepositoryStub(Task task) { this.task = task; }
        @Override public Task save(Task value) { task = value; return value; }
        @Override public Optional<Task> findById(UUID id) { return Optional.of(task); }
    }

    private static final class VersionRepositoryStub implements VersionRepository {
        private ProjectVersion version;
        @Override public ProjectVersion save(ProjectVersion value) { version = value; return value; }
        @Override public int nextVersionNumber(UUID projectId) { return 1; }
        @Override public Optional<ProjectVersion> findById(UUID id) { return Optional.ofNullable(version); }
        @Override public java.util.List<ProjectVersion> findByProjectId(UUID projectId) { return java.util.List.of(); }
    }

    private static final class ProjectRepositoryStub implements ProjectRepository {
        private final Project project;
        private ProjectRepositoryStub(Project project) { this.project = project; }
        @Override public com.example.aiproject.project.Project save(com.example.aiproject.project.Project value) { return value; }
        @Override public java.util.List<com.example.aiproject.project.Project> findAll() { return java.util.List.of(); }
        @Override public Optional<com.example.aiproject.project.Project> findById(UUID id) { return Optional.of(project); }
        @Override public void deleteById(UUID id) { }
        @Override public void updateCurrentVersion(UUID id, UUID versionId) { }
        @Override public void updateStatus(UUID id, com.example.aiproject.project.ProjectStatus status) { }
    }
}
