package com.example.aiproject.runner;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class ProcessExecutor {

    public static final int MAX_LOG_LENGTH = 16_384;

    public RunnerResult execute(RunnerOperation operation, Path workspace, Duration timeout) {
        if (operation == null || workspace == null || timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("操作、工作区和超时必须有效");
        }
        var root = workspace.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("工作区不存在");
        }
        var started = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var future = executor.submit(() -> run(operation, root));
            try {
                var result = future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
                return withDuration(result, started);
            } catch (TimeoutException exception) {
                future.cancel(true);
                return new RunnerResult(false, true, -1, "操作超时", List.of(), elapsedMillis(started));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new RunnerResult(false, true, -1, "操作被中断", List.of(), elapsedMillis(started));
        } catch (Exception exception) {
            return new RunnerResult(false, false, -1, bounded(exception.getMessage()), List.of(), elapsedMillis(started));
        }
    }

    private RunnerResult run(RunnerOperation operation, Path workspace) throws Exception {
        var process = new ProcessBuilder(command(operation))
                .directory(workspace.toFile())
                .redirectErrorStream(true)
                .start();
        var output = process.getInputStream().readAllBytes();
        var exitCode = process.waitFor();
        return new RunnerResult(exitCode == 0, false, exitCode,
                bounded(new String(output, StandardCharsets.UTF_8)), List.of(), 0);
    }

    private List<String> command(RunnerOperation operation) {
        var node = System.getProperty("os.name").toLowerCase().contains("win") ? "node.exe" : "node";
        var npm = System.getProperty("os.name").toLowerCase().contains("win") ? "npm.cmd" : "npm";
        return switch (operation) {
            case INIT, WRITE_FILES, STOP_PREVIEW -> List.of(node, "-e", "process.exit(0)");
            case CHECK -> List.of(node, "--version");
            case BUILD -> List.of(npm, "run", "build");
            case START_PREVIEW -> List.of(npm, "run", "dev", "--", "--host", "127.0.0.1");
            case READ_LOGS -> List.of(node, "-e", "console.log('runner logs')");
        };
    }

    private RunnerResult withDuration(RunnerResult result, long started) {
        return new RunnerResult(result.success(), result.timedOut(), result.exitCode(), result.logs(),
                result.artifacts(), elapsedMillis(started));
    }

    private static long elapsedMillis(long started) {
        return Duration.ofNanos(System.nanoTime() - started).toMillis();
    }

    private static String bounded(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= MAX_LOG_LENGTH ? value : value.substring(0, MAX_LOG_LENGTH);
    }
}
