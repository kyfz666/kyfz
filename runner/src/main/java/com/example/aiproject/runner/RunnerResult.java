package com.example.aiproject.runner;

import java.util.List;

public record RunnerResult(boolean success, boolean timedOut, int exitCode, String logs,
                           List<String> artifacts, long durationMillis) {
}
