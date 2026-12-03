package com.wzj.pythonreview.runner;

import com.wzj.pythonreview.config.JudgeProperties;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public abstract class AbstractProcessCodeRunner implements CodeRunner {

    private final JudgeProperties properties;

    protected AbstractProcessCodeRunner(JudgeProperties properties) {
        this.properties = properties;
    }

    protected JudgeProperties properties() {
        return properties;
    }

    protected abstract List<String> buildCommand(Path workspace);

    protected Map<String, String> environment() {
        return Map.of();
    }

    protected void validateResult(CodeRunResult result) {
    }

    protected void cleanup(Path workspace) {
    }

    @Override
    public CodeRunResult run(String sourceCode, String inputData) {
        Path workspace = null;
        try {
            workspace = Files.createTempDirectory("python-review-");
            Files.writeString(workspace.resolve("main.py"),
                    sourceCode == null ? "" : sourceCode,
                    StandardCharsets.UTF_8);
            return execute(workspace, inputData);
        } catch (IOException exception) {
            throw new CodeRunnerException("判题进程启动失败：" + exception.getMessage(), exception);
        } finally {
            cleanup(workspace);
            deleteRecursively(workspace);
        }
    }

    private CodeRunResult execute(Path workspace, String inputData) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(buildCommand(workspace));
        builder.directory(workspace.toFile());
        builder.environment().putAll(environment());

        long startedAt = System.nanoTime();
        Process process = builder.start();
        StreamCollector stdout = new StreamCollector(process.getInputStream(), properties.getMaxOutputBytes());
        StreamCollector stderr = new StreamCollector(process.getErrorStream(), properties.getMaxOutputBytes());

        Thread stdoutThread = startThread(stdout, "judge-stdout");
        Thread stderrThread = startThread(stderr, "judge-stderr");
        Thread stdinThread = startThread(() -> writeInput(process, inputData), "judge-stdin");

        boolean finished;
        try {
            finished = process.waitFor(properties.getTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new CodeRunnerException("判题进程被中断", exception);
        }

        boolean timedOut = !finished;
        if (timedOut) {
            process.destroyForcibly();
            try {
                process.waitFor(2, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        join(stdoutThread);
        join(stderrThread);
        join(stdinThread);

        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        int exitCode = timedOut ? -1 : process.exitValue();
        CodeRunResult result = new CodeRunResult(
                exitCode, timedOut, stdout.text(), stderr.text(), durationMs
        );
        validateResult(result);
        return result;
    }

    private Thread startThread(Runnable runnable, String name) {
        Thread thread = new Thread(runnable, name);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private void writeInput(Process process, String inputData) {
        try (OutputStream output = process.getOutputStream()) {
            if (inputData != null && !inputData.isEmpty()) {
                output.write(inputData.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
            // The process may have exited before consuming all input.
        }
    }

    private void join(Thread thread) {
        try {
            thread.join(2000L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void deleteRecursively(Path path) {
        if (path == null) {
            return;
        }
        try (var stream = Files.walk(path)) {
            stream.sorted(Comparator.reverseOrder()).forEach(item -> {
                try {
                    Files.deleteIfExists(item);
                } catch (IOException ignored) {
                    // Best-effort cleanup of the temporary workspace.
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup of the temporary workspace.
        }
    }

    private static final class StreamCollector implements Runnable {

        private final InputStream input;
        private final int maxBytes;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        private StreamCollector(InputStream input, int maxBytes) {
            this.input = input;
            this.maxBytes = Math.max(maxBytes, 1024);
        }

        @Override
        public void run() {
            byte[] chunk = new byte[8192];
            try {
                int read;
                while ((read = input.read(chunk)) != -1) {
                    int remaining = maxBytes - buffer.size();
                    if (remaining > 0) {
                        buffer.write(chunk, 0, Math.min(read, remaining));
                    }
                }
            } catch (IOException ignored) {
                // Stream closed when the process is forcefully terminated.
            } finally {
                try {
                    input.close();
                } catch (IOException ignored) {
                    // Ignore close failures.
                }
            }
        }

        private String text() {
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }
}