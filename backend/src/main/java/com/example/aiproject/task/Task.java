package com.example.aiproject.task;

import java.time.Instant;
import java.util.UUID;

public record Task(UUID id, UUID projectId, TaskState state, int retryCount,
                   String errorMessage, Instant createdAt, Instant updatedAt) {
}
