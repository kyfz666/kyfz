package com.example.aiproject.version;

import com.example.aiproject.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/versions")
public class VersionController {
    private final VersionRepository versionRepository;
    private final VersionService versionService;
    public VersionController(VersionRepository versionRepository, VersionService versionService) {
        this.versionRepository = versionRepository;
        this.versionService = versionService;
    }
    @GetMapping
    public ApiResponse<List<ProjectVersion>> list(@PathVariable UUID projectId) {
        return ApiResponse.ok(versionRepository.findByProjectId(projectId));
    }
    @PostMapping("/{versionId}/restore")
    public ApiResponse<Void> restore(@PathVariable UUID projectId, @PathVariable UUID versionId) {
        versionService.restore(projectId, versionId);
        return ApiResponse.ok(null);
    }
}
