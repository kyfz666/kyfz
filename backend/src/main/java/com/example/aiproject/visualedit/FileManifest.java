package com.example.aiproject.visualedit;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

public record FileManifest(Map<String, Set<Path>> componentFiles) {
}
