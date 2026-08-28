package com.example.aiproject.preview;

import java.util.UUID;

public record PreviewView(UUID id, UUID projectId, UUID versionId, int port,
                          PreviewStatus status, String url) {
}
