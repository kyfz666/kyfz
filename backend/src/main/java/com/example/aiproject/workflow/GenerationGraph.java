package com.example.aiproject.workflow;

import com.example.aiproject.model.ChatMessage;
import com.example.aiproject.model.ModelConfig;
import com.example.aiproject.model.OpenAiCompatibleClient;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class GenerationGraph {

    private static final int MAX_REPAIR_ROUNDS = 2;

    private final OpenAiCompatibleClient modelClient;
    private final ModelConfig modelConfig;
    private final Predicate<GenerationState> buildChecker;
    private final Consumer<String> eventSink;
    private final StructuredOutputParser parser = new StructuredOutputParser();

    public GenerationGraph(OpenAiCompatibleClient modelClient, Predicate<GenerationState> buildChecker,
                           Consumer<String> eventSink) {
        this(modelClient, new ModelConfig("https://api.deepseek.com", "deepseek-v4-flash", "OPENAI_API_KEY"), buildChecker, eventSink);
    }

    public GenerationGraph(OpenAiCompatibleClient modelClient, ModelConfig modelConfig,
                           Predicate<GenerationState> buildChecker, Consumer<String> eventSink) {
        this.modelClient = modelClient;
        this.modelConfig = modelConfig;
        this.buildChecker = buildChecker;
        this.eventSink = eventSink;
    }

    public GenerationState run(GenerationState state) {
        node(state, "requirements-analysis", "分析需求");
        state.pagePlan(node(state, "page-planning", "规划页面"));
        state.componentPlan(node(state, "component-planning", "规划组件和交互"));
        state.fileManifest(node(state, "file-planning", "生成文件计划"));
        node(state, "code-generation", "生成代码");
        node(state, "assembly", "组装项目");
        state.qualityReport(node(state, "quality-check", "质量检查"));

        while (true) {
            eventSink.accept("build");
            if (buildChecker.test(state)) {
                state.currentVersion("pending");
                eventSink.accept("create-version");
                eventSink.accept("start-preview");
                state.terminalState(GenerationState.TerminalState.SUCCEEDED);
                return state;
            }
            if (state.retryCount() >= MAX_REPAIR_ROUNDS) {
                state.terminalState(GenerationState.TerminalState.FAILED);
                return state;
            }
            state.incrementRetry();
            node(state, "repair-" + state.retryCount(), "修复构建错误");
        }
    }

    private String node(GenerationState state, String name, String prompt) {
        eventSink.accept(name);
        try {
            var output = modelClient.complete(modelConfig, List.of(new ChatMessage("user", prompt + "\n" + state.requirements())));
            return parser.parse(output).toString();
        } catch (RuntimeException exception) {
            throw new WorkflowException("工作流节点失败: " + name, exception);
        }
    }
}
