package com.example.aiproject.visualedit;

import java.util.Map;
import java.util.UUID;

public record EditRequest(UUID projectId, UUID versionId, ElementContext context,
                          String requirement, Map<String, String> fileChanges) {
}
