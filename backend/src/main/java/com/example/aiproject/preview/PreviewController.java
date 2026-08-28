package com.example.aiproject.preview;

import com.example.aiproject.common.ApiResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/previews")
public class PreviewController {

    private final PreviewService previewService;

    public PreviewController(PreviewService previewService) {
        this.previewService = previewService;
    }

    @PostMapping
    public ApiResponse<PreviewView> start(@PathVariable UUID projectId, @RequestParam UUID versionId) {
        return ApiResponse.ok(previewService.start(projectId, versionId));
    }

    @DeleteMapping("/{previewId}")
    public ApiResponse<Void> stop(@PathVariable UUID previewId) {
        previewService.stop(previewId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{previewId}/status")
    public ApiResponse<PreviewView> status(@PathVariable UUID previewId) {
        return ApiResponse.ok(previewService.status(previewId));
    }
}
