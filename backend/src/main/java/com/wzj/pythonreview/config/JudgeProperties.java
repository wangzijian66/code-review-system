package com.wzj.pythonreview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "judge")
public class JudgeProperties {

    private String runner = "local";

    private String pythonCommand = "python";

    private String dockerCommand = "docker";

    private String dockerImage = "python:3.13-slim";

    private int timeoutSeconds = 5;

    private int maxOutputBytes = 65536;
}
