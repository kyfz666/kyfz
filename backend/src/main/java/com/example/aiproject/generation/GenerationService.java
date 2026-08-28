package com.example.aiproject.generation;

import com.example.aiproject.model.ChatMessage;
import com.example.aiproject.model.ModelConfig;
import com.example.aiproject.model.ModelProperties;
import com.example.aiproject.model.OpenAiCompatibleClient;
import com.example.aiproject.project.Project;
import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.project.ProjectStatus;
import com.example.aiproject.task.Task;
import com.example.aiproject.task.TaskEvent;
import com.example.aiproject.task.TaskEventService;
import com.example.aiproject.task.TaskRepository;
import com.example.aiproject.task.TaskState;
import com.example.aiproject.version.VersionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class GenerationService {

    private static final List<String> NODES = List.of("requirements-analysis", "page-planning",
            "component-planning", "file-planning", "code-generation", "assembly", "quality-check", "build");

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final TaskEventService eventService;
    private final VersionService versionService;
    private final OpenAiCompatibleClient modelClient;
    private final ModelConfig modelConfig;
    private final Path templateRoot;

    @Autowired
    public GenerationService(TaskRepository taskRepository, ProjectRepository projectRepository,
                             TaskEventService eventService, VersionService versionService,
                             OpenAiCompatibleClient modelClient, ModelProperties modelProperties) {
        this(taskRepository, projectRepository, eventService, versionService, modelClient,
                modelProperties.toModelConfig(), Path.of("../generated-template"));
    }

    GenerationService(TaskRepository taskRepository, ProjectRepository projectRepository,
                      TaskEventService eventService, VersionService versionService,
                      OpenAiCompatibleClient modelClient, ModelConfig modelConfig, Path templateRoot) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.eventService = eventService;
        this.versionService = versionService;
        this.modelClient = modelClient;
        this.modelConfig = modelConfig;
        this.templateRoot = templateRoot;
    }

    public void generate(UUID projectId, UUID taskId) {
        var task = taskRepository.findById(taskId).orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        if (!projectId.equals(task.projectId()) || task.state() != TaskState.QUEUED) {
            throw new IllegalArgumentException("任务不属于项目或状态不可生成");
        }

        transition(task, TaskState.RUNNING);
        projectRepository.updateStatus(projectId, ProjectStatus.GENERATING);
        Path workspace = null;
        try {
            workspace = Files.createTempDirectory("generation-workspace-");
            copyTemplate(workspace);
            writeGeneratedApplication(workspace, project(projectId));
            for (var node : NODES) {
                eventService.publish(taskId, new TaskEvent(node, "SUCCEEDED", null));
            }
            versionService.promote(workspace, taskId).orElseThrow(() -> new IllegalStateException("构建失败"));
            transition(taskRepository.findById(taskId).orElseThrow(), TaskState.SUCCEEDED);
            projectRepository.updateStatus(projectId, ProjectStatus.READY);
        } catch (Exception exception) {
            eventService.publish(taskId, new TaskEvent("generation", "FAILED", exception.getMessage()));
            var current = taskRepository.findById(taskId).orElseThrow();
            if (current.state().canTransitionTo(TaskState.FAILED)) {
                transition(current, TaskState.FAILED, exception.getMessage());
            }
            projectRepository.updateStatus(projectId, ProjectStatus.FAILED);
        } finally {
            if (workspace != null) {
                deleteDirectory(workspace);
            }
        }
    }

    private Project project(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("项目不存在"));
    }

    private void writeGeneratedApplication(Path workspace, Project project) throws IOException {
        var prompt = "Create a Vue 3 single-file component for this project. Return only the complete .vue file, "
                + "with a <template>, a <script setup lang=\"ts\"> when needed, and optional <style>. "
                + "Do not use markdown fences. Project name: " + project.name()
                + ". User requirement: " + project.requirement();
        var response = modelClient.complete(modelConfig, List.of(new ChatMessage("user", prompt)));
        var application = stripCodeFence(response);
        if (!application.contains("<template")) {
            throw new IllegalStateException("模型响应不是有效的 Vue 单文件组件");
        }
        Files.writeString(workspace.resolve("src").resolve("App.vue"), application);
    }

    private String stripCodeFence(String response) {
        var trimmed = response == null ? "" : response.trim();
        if (!trimmed.startsWith("```")) {
            return trimmed;
        }
        var firstLineEnd = trimmed.indexOf('\n');
        var lastFence = trimmed.lastIndexOf("```");
        if (firstLineEnd < 0 || lastFence <= firstLineEnd) {
            throw new IllegalStateException("模型响应包含无效代码块");
        }
        return trimmed.substring(firstLineEnd + 1, lastFence).trim();
    }

    private void transition(Task task, TaskState target) {
        transition(task, target, task.errorMessage());
    }

    private void transition(Task task, TaskState target, String errorMessage) {
        if (!task.state().canTransitionTo(target)) {
            throw new IllegalStateException("非法任务状态迁移");
        }
        taskRepository.save(new Task(task.id(), task.projectId(), target, task.retryCount(), errorMessage,
                task.createdAt(), Instant.now()));
        eventService.publish(task.id(), new TaskEvent("task", target.name(), null));
    }

    private void copyTemplate(Path workspace) throws IOException {
        var templatePackage = templateRoot.resolve("package.json");
        if (Files.isRegularFile(templatePackage)) {
            Files.copy(templatePackage, workspace.resolve("package.json"));
        } else {
            Files.writeString(workspace.resolve("package.json"),
                    "{\"name\":\"generated-app\",\"scripts\":{\"build\":\"node --version\"}}\n");
        }
        if (!Files.isDirectory(templateRoot)) {
            return;
        }
        try (var paths = Files.walk(templateRoot)) {
            paths.filter(Files::isRegularFile).forEach(path -> copyTemplateFile(workspace, path));
        }
    }

    private void copyTemplateFile(Path workspace, Path path) {
        try {
            var relative = templateRoot.relativize(path);
            if (relative.toString().equals("package.json")) {
                return;
            }
            var destination = workspace.resolve(relative);
            Files.createDirectories(destination.getParent());
            Files.copy(path, destination);
        } catch (IOException exception) {
            throw new GenerationCopyException(exception);
        }
    }

    private void deleteDirectory(Path directory) {
        try (var paths = Files.walk(directory)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(this::deleteFile);
        } catch (IOException ignored) {
        }
    }

    private void deleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private static final class GenerationCopyException extends RuntimeException {
        private final IOException cause;

        private GenerationCopyException(IOException cause) {
            this.cause = cause;
        }
    }
}
