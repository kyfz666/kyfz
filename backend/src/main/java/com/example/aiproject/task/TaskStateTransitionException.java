package com.example.aiproject.task;

public class TaskStateTransitionException extends RuntimeException {

    public TaskStateTransitionException(TaskState from, TaskState to) {
        super("不允许的任务状态迁移: " + from + " -> " + to);
    }
}
