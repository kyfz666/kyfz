package com.example.aiproject.preview;

import java.nio.file.Path;
import java.util.UUID;

public interface PreviewProcess {

    void start(UUID previewId, Path workspace, int port);

    void stop(UUID previewId);

    boolean isAlive(UUID previewId);
}
