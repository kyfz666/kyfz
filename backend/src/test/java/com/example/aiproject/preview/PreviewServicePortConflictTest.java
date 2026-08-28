package com.example.aiproject.preview;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreviewServicePortConflictTest {

    private static final class FakePreviewProcess implements PreviewProcess {
        int startCalls;
        @Override public void start(UUID previewId, java.nio.file.Path workspace, int port) { startCalls++; }
        @Override public void stop(UUID previewId) { }
        @Override public boolean isAlive(UUID previewId) { return true; }
    }

    @Test
    void startsPreviewWhenPortIsFree() throws Exception {
        var process = new FakePreviewProcess();
        var probe = new AtomicBoolean(false);
        var service = new PreviewService(process, id -> tempWorkspace(), port -> probe.get());

        var preview = service.start(UUID.randomUUID(), UUID.randomUUID());

        assertThat(preview.status()).isEqualTo(PreviewStatus.RUNNING);
        assertThat(process.startCalls).isEqualTo(1);
        assertThat(preview.url()).isEqualTo("http://127.0.0.1:" + 4173);
    }

    @Test
    void rejectsStartWhenPortIsAlreadyInUse() throws Exception {
        var process = new FakePreviewProcess();
        var probe = new AtomicBoolean(true);
        var service = new PreviewService(process, id -> tempWorkspace(), port -> probe.get());

        var projectId = UUID.randomUUID();
        var versionId = UUID.randomUUID();

        assertThatThrownBy(() -> service.start(projectId, versionId))
                .isInstanceOf(PreviewPortInUseException.class)
                .hasMessageContaining("4173")
                .hasMessageContaining("已被占用");

        // npm 启动流程绝不应被触发，避免制造第二个孤儿进程
        assertThat(process.startCalls).isZero();
    }

    @Test
    void marksPreviewAsFailedWhenPortIsInUse() throws Exception {
        var process = new FakePreviewProcess();
        var probe = new AtomicBoolean(true);
        var service = new PreviewService(process, id -> tempWorkspace(), port -> probe.get());

        var projectId = UUID.randomUUID();
        var versionId = UUID.randomUUID();

        try {
            service.start(projectId, versionId);
        } catch (PreviewPortInUseException expected) {
            // 异常已抛出，下面验证 previews 里的 PreviewView 状态
        }

        // 反射拿到内存里的 previews map，确认有 FAILED 记录（便于 status 调用方知道启动失败）
        var previewsField = PreviewService.class.getDeclaredField("previews");
        previewsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var previews = (java.util.Map<UUID, PreviewView>) previewsField.get(service);

        var hasFailed = previews.values().stream()
                .anyMatch(view -> view.status() == PreviewStatus.FAILED);

        assertThat(hasFailed).as("应有至少一个 FAILED 的预览记录").isTrue();
    }

    private static java.nio.file.Path tempWorkspace() {
        try {
            return Files.createTempDirectory("preview-conflict-");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
