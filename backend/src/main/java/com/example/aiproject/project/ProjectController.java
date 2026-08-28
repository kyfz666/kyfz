package com.example.aiproject.project;

import com.example.aiproject.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ApiResponse<List<ProjectView>> list() {
        return ApiResponse.ok(projectService.list());
    }

    @PostMapping
    public ApiResponse<ProjectView> create(@RequestBody CreateProjectRequest request) {
        return ApiResponse.ok(projectService.create(request.name(), request.requirement()));
    }

    @GetMapping("/{projectId}")
    public ApiResponse<ProjectView> get(@PathVariable UUID projectId) {
        return ApiResponse.ok(projectService.get(projectId));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID projectId) {
        projectService.delete(projectId);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    public record CreateProjectRequest(String name, String requirement) {
    }
}
