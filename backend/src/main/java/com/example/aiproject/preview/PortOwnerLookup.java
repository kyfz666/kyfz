package com.example.aiproject.preview;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Optional;

/**
 * Best-effort lookup of the OS process that currently listens on a given TCP port.
 *
 * <p>Windows uses {@code netstat -ano}, POSIX systems use {@code lsof}. Any failure
 * (command missing, permission denied, parse error) yields an empty result so the
 * caller can still report a meaningful "port busy" error without the PID.
 */
public final class PortOwnerLookup {

    private PortOwnerLookup() {
    }

    /**
     * @return a short owner descriptor like {@code "PID 27784"} when found, otherwise empty.
     */
    public static Optional<String> findOwner(int port) {
        var windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        try {
            var command = windows
                    ? new ProcessBuilder("cmd.exe", "/c", "netstat -ano -p tcp | findstr :" + port)
                    : new ProcessBuilder("sh", "-c", "lsof -iTCP:" + port + " -sTCP:LISTEN -F p");
            command.redirectErrorStream(true);
            var process = process(command, 1500);
            if (process == null) {
                return Optional.empty();
            }
            try (var reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    var pid = windows ? parseWindowsPid(line, port) : parsePosixPid(line);
                    if (pid.isPresent()) {
                        return pid;
                    }
                }
            }
            return Optional.empty();
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static Process process(ProcessBuilder builder, int timeoutMillis) {
        try {
            var process = builder.start();
            if (!process.waitFor(timeoutMillis, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return null;
            }
            return process;
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Windows {@code netstat} line example:
     * <pre>  TCP    127.0.0.1:4173         0.0.0.0:0              LISTENING       27784</pre>
     * Last whitespace-separated token is the PID.
     */
    private static Optional<String> parseWindowsPid(String line, int port) {
        var trimmed = line.trim();
        if (!trimmed.contains(":" + port + " ")) {
            return Optional.empty();
        }
        var tokens = trimmed.split("\\s+");
        if (tokens.length < 2 || !trimmed.contains("LISTENING")) {
            return Optional.empty();
        }
        var pid = tokens[tokens.length - 1];
        return Optional.of("PID " + pid);
    }

    /**
     * POSIX {@code lsof -F p} line example:
     * <pre>p27784</pre>
     */
    private static Optional<String> parsePosixPid(String line) {
        var trimmed = line.trim();
        if (trimmed.length() <= 1 || !trimmed.startsWith("p") || !Character.isDigit(trimmed.charAt(1))) {
            return Optional.empty();
        }
        return Optional.of("PID " + trimmed.substring(1));
    }
}
