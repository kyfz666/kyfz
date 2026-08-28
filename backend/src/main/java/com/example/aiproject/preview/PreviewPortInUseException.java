package com.example.aiproject.preview;

/**
 * Thrown when a preview cannot start because its target port is already in use,
 * most commonly by an orphaned {@code vite preview} process left over from a previous
 * Backend JVM restart.
 */
public class PreviewPortInUseException extends RuntimeException {

    private final int port;
    private final String ownerHint;

    public PreviewPortInUseException(int port, String ownerHint) {
        super(formatMessage(port, ownerHint));
        this.port = port;
        this.ownerHint = ownerHint == null ? "" : ownerHint;
    }

    public int port() {
        return port;
    }

    public String ownerHint() {
        return ownerHint;
    }

    private static String formatMessage(int port, String ownerHint) {
        var base = "预览端口 " + port + " 已被占用，可能是上一轮 Backend JVM 重启后残留的 vite preview 进程。"
                + "请先杀掉占用该端口的进程再重新生成。";
        if (ownerHint == null || ownerHint.isBlank()) {
            return base + " 提示：Windows 用 `netstat -ano | findstr :" + port + "` 查询 PID；"
                    + "Linux/Mac 用 `lsof -i:" + port + "` 查询 PID。";
        }
        return base + " 占用进程信息：" + ownerHint + "。可用 `taskkill /F /PID <pid>` 或 `kill -9 <pid>` 结束。";
    }
}
