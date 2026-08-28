package com.example.aiproject.version;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

public record ProjectVersion(UUID id, UUID projectId, int versionNumber, VersionStatus status,
                             Path workspacePath, Instant createdAt) {
}
