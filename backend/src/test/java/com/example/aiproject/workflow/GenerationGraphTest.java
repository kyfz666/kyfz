package com.example.aiproject.workflow;

import com.example.aiproject.model.OpenAiCompatibleClient;
import com.example.aiproject.model.ChatMessage;
import com.example.aiproject.model.ModelConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
class GenerationGraphTest {

    private static OpenAiCompatibleClient model() {
        return new OpenAiCompatibleClient() {
            @Override
            public String complete(ModelConfig config, java.util.List<ChatMessage> messages) {
                return "{}";
            }
        };
    }

    @Test
    void executesNodesInOrderAndSucceeds() {
        var model = model();
        var events = new ArrayList<String>();
        var graph = new GenerationGraph(model, state -> true, events::add);
        var state = new GenerationState(UUID.randomUUID(), UUID.randomUUID(), "需求");

        var result = graph.run(state);

        assertThat(result.terminalState()).isEqualTo(GenerationState.TerminalState.SUCCEEDED);
        assertThat(events).containsExactly(
                "requirements-analysis", "page-planning", "component-planning", "file-planning",
                "code-generation", "assembly", "quality-check", "build", "create-version", "start-preview");
        assertThat(result.retryCount()).isZero();
    }

    @Test
    void stopsAfterTwoBuildRepairRounds() {
        var model = model();
        var events = new ArrayList<String>();
        var graph = new GenerationGraph(model, state -> false, events::add);
        var state = new GenerationState(UUID.randomUUID(), UUID.randomUUID(), "需求");

        var result = graph.run(state);

        assertThat(result.terminalState()).isEqualTo(GenerationState.TerminalState.FAILED);
        assertThat(result.retryCount()).isEqualTo(2);
        assertThat(events).containsExactly(
                "requirements-analysis", "page-planning", "component-planning", "file-planning",
                "code-generation", "assembly", "quality-check", "build", "repair-1", "build",
                "repair-2", "build");
    }
}
