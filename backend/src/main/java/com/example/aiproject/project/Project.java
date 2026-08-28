package com.example.aiproject.project;

import java.time.Instant;
import java.util.UUID;

public record Project(UUID id, String name, String requirement, ProjectStatus status,
                      UUID currentVersionId, Instant createdAt, Instant updatedAt) {
}
