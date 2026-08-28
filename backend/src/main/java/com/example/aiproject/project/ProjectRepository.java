package com.example.aiproject.project;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository {

    Project save(Project project);

    List<Project> findAll();

    Optional<Project> findById(UUID projectId);

    void deleteById(UUID projectId);

    void updateCurrentVersion(UUID projectId, UUID versionId);

    void updateStatus(UUID projectId, ProjectStatus status);
}
