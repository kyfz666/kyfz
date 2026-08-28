package com.example.aiproject.workflow;

public class IncrementalEditGraph {

    private final GenerationGraph generationGraph;

    public IncrementalEditGraph(GenerationGraph generationGraph) {
        this.generationGraph = generationGraph;
    }

    public GenerationState run(GenerationState state) {
        return generationGraph.run(state);
    }
}
