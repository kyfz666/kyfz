package com.example.aiproject.task;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskEventServiceTest {

    @Test
    void replaysEventsInPublishedOrder() {
        var service = new TaskEventService();
        var taskId = UUID.randomUUID();
        service.publish(taskId, new TaskEvent("analysis", "RUNNING", null));
        service.publish(taskId, new TaskEvent("analysis", "SUCCEEDED", null));

        assertThat(service.events(taskId)).extracting(TaskEvent::node)
                .containsExactly("analysis", "analysis");
        assertThat(service.events(taskId)).extracting(TaskEvent::status)
                .containsExactly("RUNNING", "SUCCEEDED");
    }
}
