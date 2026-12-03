package com.wzj.pythonreview.config;

import com.wzj.pythonreview.runner.CodeRunner;
import com.wzj.pythonreview.runner.DockerCodeRunner;
import com.wzj.pythonreview.runner.LocalCodeRunner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
public class CodeRunnerConfig {

    @Bean
    public LocalCodeRunner localCodeRunner(JudgeProperties properties) {
        return new LocalCodeRunner(properties);
    }

    @Bean
    public DockerCodeRunner dockerCodeRunner(JudgeProperties properties) {
        return new DockerCodeRunner(properties);
    }

    @Bean
    @Primary
    public CodeRunner codeRunner(JudgeProperties properties,
                                 LocalCodeRunner localCodeRunner,
                                 DockerCodeRunner dockerCodeRunner) {
        if ("docker".equalsIgnoreCase(properties.getRunner())) {
            log.info("Judge runner: docker (image={})", properties.getDockerImage());
            return dockerCodeRunner;
        }
        log.warn("Judge runner: local. LocalCodeRunner does not isolate student code; use JUDGE_RUNNER=docker "
                + "with Docker Desktop for the sandboxed mode required by the project.");
        return localCodeRunner;
    }
}
