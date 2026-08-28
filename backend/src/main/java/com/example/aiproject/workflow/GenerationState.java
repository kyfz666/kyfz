package com.example.aiproject.workflow;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class GenerationState {

    public enum TerminalState { RUNNING, SUCCEEDED, FAILED }

    private final UUID projectId;
    private final UUID taskId;
    private final String requirements;
    private String currentVersion;
    private String pagePlan;
    private String componentPlan;
    private String fileManifest;
    private final Set<String> changedFiles = new LinkedHashSet<>();
    private String qualityReport;
    private int retryCount;
    private TerminalState terminalState = TerminalState.RUNNING;

    public GenerationState(UUID projectId, UUID taskId, String requirements) {
        this.projectId = projectId;
        this.taskId = taskId;
        this.requirements = requirements == null ? "" : requirements;
    }

    public UUID projectId() { return projectId; }
    public UUID taskId() { return taskId; }
    public String requirements() { return requirements; }
    public String currentVersion() { return currentVersion; }
    public void currentVersion(String value) { currentVersion = value; }
    public String pagePlan() { return pagePlan; }
    public void pagePlan(String value) { pagePlan = value; }
    public String componentPlan() { return componentPlan; }
    public void componentPlan(String value) { componentPlan = value; }
    public String fileManifest() { return fileManifest; }
    public void fileManifest(String value) { fileManifest = value; }
    public Set<String> changedFiles() { return Set.copyOf(changedFiles); }
    public void addChangedFile(String path) { changedFiles.add(path); }
    public String qualityReport() { return qualityReport; }
    public void qualityReport(String value) { qualityReport = value; }
    public int retryCount() { return retryCount; }
    public void incrementRetry() { retryCount++; }
    public TerminalState terminalState() { return terminalState; }
    public void terminalState(TerminalState value) { terminalState = value; }
}
