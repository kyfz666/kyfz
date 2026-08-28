package com.example.aiproject.task;

import java.util.EnumSet;
import java.util.Map;

public enum TaskState {
    QUEUED,
    RUNNING,
    WAITING_RETRY,
    SUCCEEDED,
    FAILED,
    CANCELED;

    private static final Map<TaskState, EnumSet<TaskState>> TRANSITIONS = Map.of(
            QUEUED, EnumSet.of(RUNNING, CANCELED),
            RUNNING, EnumSet.of(WAITING_RETRY, SUCCEEDED, FAILED, CANCELED),
            WAITING_RETRY, EnumSet.of(RUNNING, FAILED, CANCELED),
            SUCCEEDED, EnumSet.noneOf(TaskState.class),
            FAILED, EnumSet.of(RUNNING),
            CANCELED, EnumSet.noneOf(TaskState.class));

    public boolean canTransitionTo(TaskState target) {
        return TRANSITIONS.get(this).contains(target);
    }
}
