package com.example.aiproject.preview;

import com.example.aiproject.version.VersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

@Service
public class PreviewService {

    private final PreviewProcess previewProcess;
    private final Function<UUID, Path> workspaceResolver;
    private final PortProbe portProbe;
    private final AtomicInteger nextPort = new AtomicInteger(4173);
    private final Map<UUID, PreviewView> previews = new ConcurrentHashMap<>();

    @Autowired
    public PreviewService(PreviewProcess previewProcess, VersionRepository versionRepository) {
        this(previewProcess, versionId -> versionRepository.findById(versionId)
                .orElseThrow(() -> new IllegalArgumentException("版本不存在"))
                .workspacePath());
    }

    public PreviewService(PreviewProcess previewProcess, Function<UUID, Path> workspaceResolver) {
        this(previewProcess, workspaceResolver, PortProbe.defaultProbe());
    }

    public PreviewService(PreviewProcess previewProcess, Function<UUID, Path> workspaceResolver, PortProbe portProbe) {
        this.previewProcess = previewProcess;
        this.workspaceResolver = workspaceResolver;
        this.portProbe = portProbe == null ? PortProbe.defaultProbe() : portProbe;
    }

    public PreviewView start(UUID projectId, UUID versionId) {
        var id = UUID.randomUUID();
        var port = nextPort.getAndIncrement();
        var starting = new PreviewView(id, projectId, versionId, port, PreviewStatus.STARTING,
                "http://127.0.0.1:" + port);
        previews.put(id, starting);

        if (portProbe.isPortInUse(port)) {
            var ownerHint = PortOwnerLookup.findOwner(port).orElse("");
            var failed = new PreviewView(id, projectId, versionId, port, PreviewStatus.FAILED, starting.url());
            previews.put(id, failed);
            throw new PreviewPortInUseException(port, ownerHint);
        }

        try {
            previewProcess.start(id, workspaceResolver.apply(versionId), port);
            var running = new PreviewView(id, projectId, versionId, port, PreviewStatus.RUNNING, starting.url());
            previews.put(id, running);
            return running;
        } catch (RuntimeException exception) {
            var failed = new PreviewView(id, projectId, versionId, port, PreviewStatus.FAILED, starting.url());
            previews.put(id, failed);
            throw exception;
        }
    }

    public void stop(UUID previewId) {
        var current = previews.get(previewId);
        if (current == null || current.status() == PreviewStatus.STOPPED) {
            return;
        }
        previewProcess.stop(previewId);
        previews.put(previewId, new PreviewView(current.id(), current.projectId(), current.versionId(), current.port(),
                PreviewStatus.STOPPED, current.url()));
    }

    public PreviewView status(UUID previewId) {
        var view = previews.get(previewId);
        if (view == null) {
            throw new IllegalArgumentException("预览不存在");
        }
        if (view.status() == PreviewStatus.RUNNING && !previewProcess.isAlive(previewId)) {
            var failed = new PreviewView(view.id(), view.projectId(), view.versionId(), view.port(),
                    PreviewStatus.FAILED, view.url());
            previews.put(previewId, failed);
            return failed;
        }
        return view;
    }
}
