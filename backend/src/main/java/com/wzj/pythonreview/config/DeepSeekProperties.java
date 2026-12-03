package com.wzj.pythonreview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Data
@Component
@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekProperties {

    private String apiKey = "";

    private String baseUrl = "https://api.deepseek.com";

    private String model = "deepseek-flash";

    private int connectTimeoutSeconds = 10;

    private int readTimeoutSeconds = 60;

    private BigDecimal inputPricePerMillionTokens = new BigDecimal("2.00");

    private BigDecimal outputPricePerMillionTokens = new BigDecimal("8.00");
}
