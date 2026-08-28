package com.example.aiproject.runner;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessExecutorTest {

    @Test
    void legalCheckOperationReturnsSuccessfulResult() throws Exception {
        var workspace = Files.createTempDirectory("runner-workspace-");

        var result = new ProcessExecutor().execute(RunnerOperation.CHECK, workspace, Duration.ofSeconds(10));

        assertThat(result.success()).isTrue();
        assertThat(result.exitCode()).isZero();
        assertThat(result.logs()).isNotBlank();
    }

    @Test
    void timeoutTerminatesLongRunningOperation() throws Exception {
        var workspace = Files.createTempDirectory("runner-workspace-");
        Files.writeString(workspace.resolve("package.json"), "{\"scripts\":{\"dev\":\"node -e \\\"setTimeout(() => {}, 10000)\\\"\"}}\n");

        var result = new ProcessExecutor().execute(RunnerOperation.START_PREVIEW, workspace, Duration.ofMillis(50));

        assertThat(result.success()).isFalse();
        assertThat(result.timedOut()).isTrue();
    }

    @Test
    void logOutputIsBounded() throws Exception {
        var workspace = Files.createTempDirectory("runner-workspace-");

        var result = new ProcessExecutor().execute(RunnerOperation.READ_LOGS, workspace, Duration.ofSeconds(10));

        assertThat(result.logs()).hasSizeLessThanOrEqualTo(ProcessExecutor.MAX_LOG_LENGTH);
    }
}
