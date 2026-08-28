package com.example.aiproject.visualedit;

import java.util.Map;
import java.util.UUID;

public record ElementContext(UUID projectId, UUID versionId, String route, String componentId,
                             String domPath, String elementTag, String visibleText,
                             Map<String, String> attributes, BoundingRect boundingRect) {
}
