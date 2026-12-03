package com.wzj.pythonreview.runner;

public record CodeRunResult(
        int exitCode,
        boolean timedOut,
        String stdout,
        String stderr,
        long durationMs
) {
}