package com.example.aiproject.workflow;

import java.util.UUID;

public record WorkflowRunView(UUID taskId, GenerationState.TerminalState state, int retryCount) {
}
