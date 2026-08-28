package com.example.aiproject.runner;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkspaceGuardTest {

    private final WorkspaceGuard guard = new WorkspaceGuard();

    @Test
    void resolvesPathInsideWorkspace() {
        var root = Path.of("C:/workspace");

        assertThat(guard.resolve(root, "src/App.vue"))
                .isEqualTo(root.resolve("src/App.vue").normalize());
    }

    @Test
    void rejectsTraversalAbsoluteAndEncodedTraversalPaths() {
        var root = Path.of("C:/workspace");

        assertThatThrownBy(() -> guard.resolve(root, "../outside.txt"))
                .isInstanceOf(WorkspaceSecurityException.class);
        assertThatThrownBy(() -> guard.resolve(root, "C:/outside.txt"))
                .isInstanceOf(WorkspaceSecurityException.class);
        assertThatThrownBy(() -> guard.resolve(root, "%2e%2e/%2e%2e/outside.txt"))
                .isInstanceOf(WorkspaceSecurityException.class);
    }
}
