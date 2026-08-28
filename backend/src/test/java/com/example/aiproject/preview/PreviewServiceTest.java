package com.example.aiproject.preview;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PreviewServiceTest {

    @Test
    void stopIsIdempotent() throws Exception {
        var process = new FakePreviewProcess();
        var service = new PreviewService(process, id -> {
            try {
                return Files.createTempDirectory("preview-");
            } catch (java.io.IOException exception) {
                throw new IllegalStateException(exception);
            }
        });
        var projectId = UUID.randomUUID();
        var versionId = UUID.randomUUID();

        var preview = service.start(projectId, versionId);

        service.stop(preview.id());
        service.stop(preview.id());

        assertThat(process.stopCalls).isEqualTo(1);
        assertThat(service.status(preview.id()).status()).isEqualTo(PreviewStatus.STOPPED);
    }

    @Test
    void marksUnexpectedProcessExitAsFailed() {
        var process = new FakePreviewProcess();
        var service = new PreviewService(process, ignored -> java.nio.file.Path.of("."));
        var preview = service.start(UUID.randomUUID(), UUID.randomUUID());
        process.alive = false;

        assertThat(service.status(preview.id()).status()).isEqualTo(PreviewStatus.FAILED);
    }

    private static final class FakePreviewProcess implements PreviewProcess {
        private int stopCalls;
        private boolean alive = true;
        @Override public void start(UUID previewId, java.nio.file.Path workspace, int port) { }
        @Override public void stop(UUID previewId) { stopCalls++; }
        @Override public boolean isAlive(UUID previewId) { return alive; }
    }
}
