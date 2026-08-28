package com.example.aiproject.task;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcTaskRepository implements TaskRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcTaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Task save(Task task) {
        jdbcTemplate.update("""
                INSERT INTO generation_tasks (id, project_id, state, retry_count, error_message, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET state = excluded.state, retry_count = excluded.retry_count,
                    error_message = excluded.error_message, updated_at = excluded.updated_at
                """, task.id().toString(), task.projectId().toString(), task.state().name(), task.retryCount(),
                task.errorMessage(), task.createdAt().toString(), task.updatedAt().toString());
        return task;
    }

    @Override
    public Optional<Task> findById(UUID taskId) {
        return jdbcTemplate.query("SELECT * FROM generation_tasks WHERE id = ?", this::mapRow, taskId.toString())
                .stream().findFirst();
    }

    private Task mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new Task(UUID.fromString(resultSet.getString("id")),
                UUID.fromString(resultSet.getString("project_id")),
                TaskState.valueOf(resultSet.getString("state")), resultSet.getInt("retry_count"),
                resultSet.getString("error_message"), Instant.parse(resultSet.getString("created_at")),
                Instant.parse(resultSet.getString("updated_at")));
    }
}
