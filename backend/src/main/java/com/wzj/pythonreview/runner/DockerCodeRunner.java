package com.wzj.pythonreview.runner;

import com.wzj.pythonreview.config.JudgeProperties;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DockerCodeRunner extends AbstractProcessCodeRunner {

    public DockerCodeRunner(JudgeProperties properties) {
        super(properties);
    }

    @Override
    protected List<String> buildCommand(Path workspace) {
        String mount = workspace.toAbsolutePath() + ":/workspace:ro";
        return List.of(
                properties().getDockerCommand(), "run",
                "--rm",
                "-i",
                "--name", containerName(workspace),
                "--network", "none",
                "--cpus", "0.5",
                "--memory", "128m",
                "--pids-limit", "64",
                "-v", mount,
                "-w", "/workspace",
                properties().getDockerImage(),
                "python", "main.py"
        );
    }

    @Override
    protected void validateResult(CodeRunResult result) {
        String stderr = result.stderr() == null ? "" : result.stderr().strip();
        boolean dockerFailure = result.exitCode() == 125
                || stderr.startsWith("docker:")
                || stderr.contains("Cannot connect to the Docker daemon")
                || stderr.contains("error during connect");
        if (dockerFailure) {
            throw new CodeRunnerException("Docker 判题环境不可用：" + stderr);
        }
    }

    @Override
    protected void cleanup(Path workspace) {
        if (workspace == null) {
            return;
        }
        ProcessBuilder builder = new ProcessBuilder(
                properties().getDockerCommand(), "rm", "-f", containerName(workspace)
        );
        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            process.waitFor(5, TimeUnit.SECONDS);
        } catch (IOException ignored) {
            // Docker may be unavailable; the original run already exposes that error.
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private String containerName(Path workspace) {
        return workspace.getFileName().toString();
    }
}