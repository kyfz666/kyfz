package com.example.aiproject.project;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public ProjectView create(String name, String requirement) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("项目名称不能为空");
        }
        var now = Instant.now();
        var project = new Project(UUID.randomUUID(), name.trim(), requirement == null ? "" : requirement,
                ProjectStatus.DRAFT, null, now, now);
        projectRepository.save(project);
        return toView(project);
    }

    public List<ProjectView> list() {
        return projectRepository.findAll().stream().map(this::toView).toList();
    }

    public ProjectView get(UUID projectId) {
        return projectRepository.findById(projectId)
                .map(this::toView)
                .orElseThrow(() -> new ValidationException("项目不存在"));
    }

    public void delete(UUID projectId) {
        projectRepository.deleteById(projectId);
    }

    private ProjectView toView(Project project) {
        return new ProjectView(project.id(), project.name(), project.requirement(), project.status(),
                project.currentVersionId(), project.createdAt(), project.updatedAt());
    }
}
