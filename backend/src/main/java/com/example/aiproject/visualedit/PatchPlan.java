package com.example.aiproject.visualedit;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record PatchPlan(UUID editTaskId, UUID projectId, UUID versionId, Set<Path> files,
                        Map<Path, String> changes, String requirement) {
}
