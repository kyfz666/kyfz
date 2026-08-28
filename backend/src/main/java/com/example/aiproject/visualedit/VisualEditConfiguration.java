package com.example.aiproject.visualedit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

@Configuration
public class VisualEditConfiguration {

    @Bean
    public SourceMapper sourceMapper(@Value("${runner.workspace-root:./workspaces}") String workspaceRoot) {
        return new SourceMapper(Path.of(workspaceRoot));
    }

    @Bean
    public FileManifest fileManifest() {
        return new FileManifest(Map.of("app-root", Set.of(Path.of("src/App.vue"))));
    }
}
