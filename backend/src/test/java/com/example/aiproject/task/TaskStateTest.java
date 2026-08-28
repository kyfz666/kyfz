package com.example.aiproject.task;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskStateTest {

    @Test
    void allowsQueuedRunningSucceeded() {
        assertThat(TaskState.QUEUED.canTransitionTo(TaskState.RUNNING)).isTrue();
        assertThat(TaskState.RUNNING.canTransitionTo(TaskState.SUCCEEDED)).isTrue();
    }

    @Test
    void rejectsSucceededRunning() {
        assertThat(TaskState.SUCCEEDED.canTransitionTo(TaskState.RUNNING)).isFalse();
    }
}
