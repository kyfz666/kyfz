package com.example.aiproject.version;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface VersionRepository {

    ProjectVersion save(ProjectVersion version);

    int nextVersionNumber(UUID projectId);

    Optional<ProjectVersion> findById(UUID versionId);

    List<ProjectVersion> findByProjectId(UUID projectId);
}
