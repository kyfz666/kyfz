package com.example.aiproject.quality;

import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class QualityService {

    public boolean buildPassed(Path workspace) {
        return Files.isDirectory(workspace) && Files.exists(workspace.resolve("package.json"));
    }

    public QualityReport aggregate(boolean typeCheckPassed, boolean lintPassed, boolean dependenciesAllowed,
                                   boolean buildPassed, List<String> errors) {
        return new QualityReport(typeCheckPassed, lintPassed, dependenciesAllowed, buildPassed,
                errors == null ? List.of() : List.copyOf(errors));
    }
}
