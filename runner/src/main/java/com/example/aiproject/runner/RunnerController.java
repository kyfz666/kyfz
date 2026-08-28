package com.example.aiproject.runner;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import java.nio.file.Path;
import java.nio.file.Files;

@RestController
@RequestMapping("/api/runner")
public class RunnerController {

    private final ProcessExecutor processExecutor;
    private final WorkspaceGuard workspaceGuard;
    private final Path workspaceRoot;

    public RunnerController(ProcessExecutor processExecutor, WorkspaceGuard workspaceGuard,
                            @Value("${runner.workspace-root:./workspaces}") String workspaceRoot) {
        this.processExecutor = processExecutor;
        this.workspaceGuard = workspaceGuard;
        this.workspaceRoot = Path.of(workspaceRoot);
        try { Files.createDirectories(this.workspaceRoot); }
        catch (java.io.IOException exception) { throw new IllegalStateException("无法创建 Runner 工作区", exception); }
    }

    @PostMapping("/execute")
    public RunnerResult execute(@RequestBody RunnerRequest request) {
        var workspace = workspaceGuard.resolve(workspaceRoot, request.workspace());
        return processExecutor.execute(request.operation(), workspace, request.timeout());
    }
}
