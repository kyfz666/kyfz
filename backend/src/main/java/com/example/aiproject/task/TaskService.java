package com.example.aiproject.task;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public TaskView createGenerationTask(UUID projectId) {
        var now = Instant.now();
        var task = new Task(UUID.randomUUID(), projectId, TaskState.QUEUED, 0, null, now, now);
        taskRepository.save(task);
        return toView(task);
    }

    public TaskView get(UUID taskId) {
        return taskRepository.findById(taskId).map(this::toView)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在"));
    }

    public TaskView transition(UUID taskId, TaskState target) {
        var current = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        if (!current.state().canTransitionTo(target)) {
            throw new TaskStateTransitionException(current.state(), target);
        }
        var updated = new Task(current.id(), current.projectId(), target, current.retryCount(),
                current.errorMessage(), current.createdAt(), Instant.now());
        taskRepository.save(updated);
        return toView(updated);
    }

    public TaskView cancel(UUID taskId) {
        return transition(taskId, TaskState.CANCELED);
    }

    public TaskView retry(UUID taskId) {
        return transition(taskId, TaskState.RUNNING);
    }

    private TaskView toView(Task task) {
        return new TaskView(task.id(), task.projectId(), task.state(), task.retryCount(), task.errorMessage(),
                task.createdAt(), task.updatedAt());
    }
}
