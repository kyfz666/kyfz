package com.example.aiproject.project;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcProjectRepository implements ProjectRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcProjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Project save(Project project) {
        jdbcTemplate.update("""
                INSERT INTO projects (id, name, requirement, status, current_version_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET name = excluded.name, requirement = excluded.requirement,
                    status = excluded.status, current_version_id = excluded.current_version_id,
                    updated_at = excluded.updated_at
                """, project.id().toString(), project.name(), project.requirement(), project.status().name(),
                project.currentVersionId() == null ? null : project.currentVersionId().toString(),
                project.createdAt().toString(), project.updatedAt().toString());
        return project;
    }

    @Override
    public List<Project> findAll() {
        return jdbcTemplate.query("SELECT * FROM projects ORDER BY created_at", this::mapRow);
    }

    @Override
    public Optional<Project> findById(UUID projectId) {
        return jdbcTemplate.query("SELECT * FROM projects WHERE id = ?", this::mapRow, projectId.toString())
                .stream().findFirst();
    }

    @Override
    public void deleteById(UUID projectId) {
        jdbcTemplate.update("DELETE FROM projects WHERE id = ?", projectId.toString());
    }

    @Override
    public void updateCurrentVersion(UUID projectId, UUID versionId) {
        jdbcTemplate.update("UPDATE projects SET current_version_id = ?, updated_at = ? WHERE id = ?",
                versionId.toString(), Instant.now().toString(), projectId.toString());
    }

    @Override
    public void updateStatus(UUID projectId, ProjectStatus status) {
        jdbcTemplate.update("UPDATE projects SET status = ?, updated_at = ? WHERE id = ?",
                status.name(), Instant.now().toString(), projectId.toString());
    }

    private Project mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        var currentVersion = resultSet.getString("current_version_id");
        return new Project(UUID.fromString(resultSet.getString("id")), resultSet.getString("name"),
                resultSet.getString("requirement"), ProjectStatus.valueOf(resultSet.getString("status")),
                currentVersion == null ? null : UUID.fromString(currentVersion),
                Instant.parse(resultSet.getString("created_at")), Instant.parse(resultSet.getString("updated_at")));
    }
}
