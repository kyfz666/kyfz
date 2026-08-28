package com.example.aiproject.visualedit;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SourceMapperTest {

    @Test
    void mapsKnownComponentToDeclaredFile() {
        var root = Path.of("C:/workspace");
        var manifest = new FileManifest(Map.of("dashboard-card", Set.of(Path.of("src/components/DashboardCard.vue"))));
        var context = context("dashboard-card");

        assertThat(new SourceMapper(root).findFiles(context, manifest))
                .containsExactly(root.resolve("src/components/DashboardCard.vue").normalize());
    }

    @Test
    void rejectsUnknownComponentAndOutOfWorkspaceFile() {
        var root = Path.of("C:/workspace");
        var mapper = new SourceMapper(root);
        assertThatThrownBy(() -> mapper.findFiles(context("unknown"), new FileManifest(Map.of())))
                .isInstanceOf(VisualEditException.class);
        var manifest = new FileManifest(Map.of("card", Set.of(Path.of("../../outside.vue"))));
        assertThatThrownBy(() -> mapper.findFiles(context("card"), manifest))
                .isInstanceOf(VisualEditException.class);
    }

    private static ElementContext context(String componentId) {
        return new ElementContext(UUID.randomUUID(), UUID.randomUUID(), "/dashboard", componentId,
                "0", "div", "Card", Map.of(), new BoundingRect(0, 0, 10, 10));
    }
}
