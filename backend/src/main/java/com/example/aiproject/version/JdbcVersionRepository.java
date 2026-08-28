package com.example.aiproject.version;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

@Repository
public class JdbcVersionRepository implements VersionRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcVersionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ProjectVersion save(ProjectVersion version) {
        jdbcTemplate.update("""
                INSERT INTO project_versions (id, project_id, version_number, status, workspace_path, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """, version.id().toString(), version.projectId().toString(), version.versionNumber(),
                version.status().name(), version.workspacePath().toString(), version.createdAt().toString());
        return version;
    }

    @Override
    public int nextVersionNumber(UUID projectId) {
        Integer current = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(version_number), 0) FROM project_versions WHERE project_id = ?",
                Integer.class, projectId.toString());
        return current + 1;
    }

    @Override
    public Optional<ProjectVersion> findById(UUID versionId) {
        return jdbcTemplate.query("SELECT * FROM project_versions WHERE id = ?", this::mapRow, versionId.toString())
                .stream().findFirst();
    }

    @Override
    public List<ProjectVersion> findByProjectId(UUID projectId) {
        return jdbcTemplate.query("SELECT * FROM project_versions WHERE project_id = ? ORDER BY version_number",
                this::mapRow, projectId.toString());
    }

    private ProjectVersion mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ProjectVersion(UUID.fromString(resultSet.getString("id")),
                UUID.fromString(resultSet.getString("project_id")), resultSet.getInt("version_number"),
                VersionStatus.valueOf(resultSet.getString("status")), Path.of(resultSet.getString("workspace_path")),
                Instant.parse(resultSet.getString("created_at")));
    }
}
