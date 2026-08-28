package com.example.aiproject.visualedit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/edit-tasks")
public class EditTaskController {

    private final PatchService patchService;

    public EditTaskController(PatchService patchService) {
        this.patchService = patchService;
    }

    @PostMapping
    public PatchPlan create(@PathVariable UUID projectId, @RequestBody EditRequest request) {
        if (!projectId.equals(request.projectId())) throw new VersionConflictException();
        return patchService.createPatch(request);
    }

    @GetMapping("/{taskId}/diff")
    public PatchPlan diff(@PathVariable UUID taskId) {
        return patchService.getPlan(taskId);
    }

    @PostMapping("/{taskId}/apply")
    public boolean apply(@PathVariable UUID taskId) {
        return patchService.apply(taskId);
    }
}
