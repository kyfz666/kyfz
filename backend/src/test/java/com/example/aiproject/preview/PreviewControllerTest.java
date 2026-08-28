package com.example.aiproject.preview;

import com.example.aiproject.common.ApiResponse;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PreviewControllerTest {

    @Test
    void wrapsStartedPreviewInTheStandardApiResponse() {
        var projectId = UUID.randomUUID();
        var versionId = UUID.randomUUID();
        var preview = new PreviewView(UUID.randomUUID(), projectId, versionId, 4173,
                PreviewStatus.RUNNING, "http://127.0.0.1:4173");
        var previewService = new PreviewService(new NoOpPreviewProcess(), ignored -> Path.of(".")) {
            @Override
            public PreviewView start(UUID requestedProjectId, UUID requestedVersionId) {
                return preview;
            }
        };

        Object response = new PreviewController(previewService).start(projectId, versionId);

        assertThat(response).isInstanceOf(ApiResponse.class);
        assertThat(((ApiResponse<?>) response).data()).isEqualTo(preview);
    }

    private static final class NoOpPreviewProcess implements PreviewProcess {
        @Override public void start(UUID previewId, Path workspace, int port) { }
        @Override public void stop(UUID previewId) { }
        @Override public boolean isAlive(UUID previewId) { return false; }
    }
}
