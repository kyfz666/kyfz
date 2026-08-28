package com.example.aiproject.preview;

/**
 * Probes whether a TCP port is already in use before launching a preview process.
 *
 * <p>Injected into {@link PreviewService} so unit tests can fake "port busy" without
 * depending on the real local socket state.
 */
@FunctionalInterface
public interface PortProbe {

    /**
     * @return {@code true} when something is already listening on {@code port}.
     */
    boolean isPortInUse(int port);

    /**
     * Default implementation: tries to bind a {@link java.net.ServerSocket} on the port.
     * If the bind succeeds the port is free; otherwise it is considered in use.
     */
    static PortProbe defaultProbe() {
        return port -> {
            try (var socket = new java.net.ServerSocket(port)) {
                socket.setReuseAddress(false);
                return false;
            } catch (java.io.IOException exception) {
                return true;
            }
        };
    }
}
