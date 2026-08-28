package com.example.aiproject.visualedit;

import com.example.aiproject.project.Project;
import com.example.aiproject.project.ProjectRepository;
import com.example.aiproject.project.ProjectStatus;
import com.example.aiproject.quality.QualityService;
import com.example.aiproject.version.ProjectVersion;
import com.example.aiproject.version.VersionRepository;
import com.example.aiproject.version.VersionStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PatchServiceTest {

    @Test
    void rejectsVersionConflictBeforeCreatingPatch() throws Exception {
        var projectId = UUID.randomUUID();
        var currentVersion = UUID.randomUUID();
        var requestedVersion = UUID.randomUUID();
        var projectRepository = new ProjectRepositoryStub(new Project(projectId, "p", "r", ProjectStatus.READY,
                currentVersion, Instant.now(), Instant.now()));
        var mapper = new SourceMapper(Files.createTempDirectory("workspace-"));
        var service = new PatchService(projectRepository, mapper, new FileManifest(Map.of()),
                new QualityService(), new VersionRepositoryStub());

        assertThatThrownBy(() -> service.createPatch(new EditRequest(projectId, requestedVersion,
                new ElementContext(projectId, requestedVersion, "/", "unknown", "", "div", "", Map.of(),
                        new BoundingRect(0, 0, 1, 1)), "change", Map.of())))
                .isInstanceOf(VersionConflictException.class);
    }

    private static final class ProjectRepositoryStub implements ProjectRepository {
        private final Project project;
        private ProjectRepositoryStub(Project project) { this.project = project; }
        @Override public Project save(Project value) { return value; }
        @Override public java.util.List<Project> findAll() { return java.util.List.of(project); }
        @Override public Optional<Project> findById(UUID id) { return Optional.of(project); }
        @Override public void deleteById(UUID id) { }
        @Override public void updateCurrentVersion(UUID id, UUID versionId) { }
        @Override public void updateStatus(UUID id, com.example.aiproject.project.ProjectStatus status) { }
    }

    private static final class VersionRepositoryStub implements VersionRepository {
        @Override public ProjectVersion save(ProjectVersion version) { return version; }
        @Override public int nextVersionNumber(UUID projectId) { return 1; }
        @Override public Optional<ProjectVersion> findById(UUID versionId) { return Optional.empty(); }
        @Override public java.util.List<ProjectVersion> findByProjectId(UUID projectId) { return java.util.List.of(); }
    }
}
