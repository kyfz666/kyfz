package com.example.aiproject.workflow;

import com.example.aiproject.model.OpenAiCompatibleClient;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class WorkflowService {

    private final OpenAiCompatibleClient modelClient;

    public WorkflowService(OpenAiCompatibleClient modelClient) {
        this.modelClient = modelClient;
    }

    public WorkflowRunView startGeneration(UUID projectId, UUID taskId) {
        var state = new GenerationState(projectId, taskId, "");
        var result = new GenerationGraph(modelClient, current -> true, ignored -> { }).run(state);
        return new WorkflowRunView(taskId, result.terminalState(), result.retryCount());
    }
}
