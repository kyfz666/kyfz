package com.example.aiproject.integration;

import com.example.aiproject.project.ProjectService;
import com.example.aiproject.task.TaskService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GenerationFlowIT {

    @Test
    void exposesStableProjectAndTaskServiceContracts() throws Exception {
        assertThat(ProjectService.class.getDeclaredMethod("create", String.class, String.class)).isNotNull();
        assertThat(TaskService.class.getDeclaredMethod("createGenerationTask", java.util.UUID.class)).isNotNull();
    }
}
