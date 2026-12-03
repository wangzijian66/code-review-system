package com.wzj.pythonreview.config;

import com.wzj.pythonreview.service.DeepSeekReviewClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DeepSeekConfig {

    @Bean
    public DeepSeekReviewClient deepSeekReviewClient(DeepSeekProperties properties) {
        return new DeepSeekReviewClient(properties);
    }
}
