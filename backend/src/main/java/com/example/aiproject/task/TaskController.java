package com.example.aiproject.task;

import com.example.aiproject.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/generation-tasks")
    public ApiResponse<TaskView> create(@PathVariable UUID projectId) {
        return ApiResponse.ok(taskService.createGenerationTask(projectId));
    }

    @GetMapping("/tasks/{taskId}")
    public ApiResponse<TaskView> get(@PathVariable UUID taskId) {
        return ApiResponse.ok(taskService.get(taskId));
    }

    @PostMapping("/tasks/{taskId}/cancel")
    public ApiResponse<TaskView> cancel(@PathVariable UUID taskId) {
        return ApiResponse.ok(taskService.cancel(taskId));
    }

    @PostMapping("/tasks/{taskId}/retry")
    public ApiResponse<TaskView> retry(@PathVariable UUID taskId) {
        return ApiResponse.ok(taskService.retry(taskId));
    }
}
