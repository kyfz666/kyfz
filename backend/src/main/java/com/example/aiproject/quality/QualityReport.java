package com.example.aiproject.quality;

import java.util.List;

public record QualityReport(boolean typeCheckPassed, boolean lintPassed, boolean dependenciesAllowed,
                            boolean buildPassed, List<String> errors) {

    public boolean passed() {
        return typeCheckPassed && lintPassed && dependenciesAllowed && buildPassed;
    }
}
