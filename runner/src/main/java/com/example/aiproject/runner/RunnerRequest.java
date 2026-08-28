package com.example.aiproject.runner;

import java.time.Duration;
import java.util.UUID;

public record RunnerRequest(UUID taskId, UUID projectId, UUID versionId, RunnerOperation operation,
                            String workspace, Duration timeout) {
}
