package com.wzj.pythonreview.service;

import com.wzj.pythonreview.config.DeepSeekProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DeepSeekReviewClient {

    private static final int MAX_ERROR_BODY_CHARS = 500;

    private final DeepSeekProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClient restClient;

    public DeepSeekReviewClient(DeepSeekProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(Math.max(properties.getConnectTimeoutSeconds(), 1)));
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(properties.getReadTimeoutSeconds(), 1)));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public DeepSeekChatResponse chat(String systemPrompt, String userPrompt) {
        String apiKey = properties.getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            throw new DeepSeekException("未配置 DEEPSEEK_API_KEY，AI 评阅不可用");
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userPrompt));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", StringUtils.hasText(properties.getModel()) ? properties.getModel() : "deepseek-flash");
        body.put("messages", messages);
        body.put("temperature", 0.2);
        body.put("stream", false);
        body.put("response_format", Map.of("type", "json_object"));

        String baseUrl = StringUtils.hasText(properties.getBaseUrl())
                ? properties.getBaseUrl().replaceAll("/+$", "")
                : "https://api.deepseek.com";
        String url = baseUrl + "/chat/completions";
        try {
            String raw = restClient.post()
                    .uri(URI.create(url))
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.size() == 0) {
                throw new DeepSeekException("DeepSeek 返回内容缺少 choices");
            }
            String content = choices.get(0).path("message").path("content").asText("");
            if (!StringUtils.hasText(content)) {
                throw new DeepSeekException("DeepSeek 返回内容为空");
            }
            JsonNode usage = root.path("usage");
            int promptTokens = usage.path("prompt_tokens").asInt(0);
            int completionTokens = usage.path("completion_tokens").asInt(0);
            return new DeepSeekChatResponse(content, promptTokens, completionTokens);
        } catch (RestClientResponseException exception) {
            throw new DeepSeekException("DeepSeek API 返回 " + exception.getStatusCode().value()
                    + "：" + abbreviate(exception.getResponseBodyAsString()), exception);
        } catch (ResourceAccessException exception) {
            throw new DeepSeekException("DeepSeek API 网络请求失败：" + exception.getMessage(), exception);
        } catch (DeepSeekException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new DeepSeekException("DeepSeek API 响应解析失败：" + exception.getMessage(), exception);
        }
    }

    private String abbreviate(String value) {
        if (value == null || value.isBlank()) {
            return "无错误详情";
        }
        String cleaned = value.strip();
        return cleaned.length() <= MAX_ERROR_BODY_CHARS
                ? cleaned
                : cleaned.substring(0, MAX_ERROR_BODY_CHARS) + "...";
    }

    public record DeepSeekChatResponse(String content, int promptTokens, int completionTokens) {
    }
}
