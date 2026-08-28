package com.example.aiproject.generation;

import com.example.aiproject.common.ApiResponse;
import com.example.aiproject.task.TaskEventService;
import com.example.aiproject.task.TaskService;
import com.example.aiproject.task.TaskView;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class GenerationController {

    private final GenerationService generationService;
    private final TaskService taskService;
    private final TaskEventService eventService;

    public GenerationController(GenerationService generationService, TaskService taskService, TaskEventService eventService) {
        this.generationService = generationService;
        this.taskService = taskService;
        this.eventService = eventService;
    }

    @PostMapping("/projects/{projectId}/generation-tasks/{taskId}/start")
    public ApiResponse<TaskView> start(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        generationService.generate(projectId, taskId);
        return ApiResponse.ok(taskService.get(taskId));
    }

    @GetMapping("/tasks/{taskId}/events")
    public SseEmitter events(@PathVariable UUID taskId) {
        return eventService.subscribe(taskId);
    }
}
