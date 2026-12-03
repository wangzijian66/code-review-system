package com.wzj.pythonreview.runner;

import com.wzj.pythonreview.config.JudgeProperties;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class LocalCodeRunner extends AbstractProcessCodeRunner {

    public LocalCodeRunner(JudgeProperties properties) {
        super(properties);
    }

    @Override
    protected List<String> buildCommand(Path workspace) {
        return List.of(properties().getPythonCommand(), "main.py");
    }

    @Override
    protected Map<String, String> environment() {
        return Map.of(
                "PYTHONIOENCODING", "utf-8",
                "PYTHONUTF8", "1",
                "PYTHONDONTWRITEBYTECODE", "1"
        );
    }
}