package com.wzj.pythonreview.service;

import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.config.DeepSeekProperties;
import com.wzj.pythonreview.dto.AiSuggestRequest;
import com.wzj.pythonreview.service.DeepSeekReviewClient.DeepSeekChatResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAssignmentSuggesterTest {

    @Mock
    private DeepSeekReviewClient deepSeekReviewClient;

    @Mock
    private AiSuggestJsonParser jsonParser;

    @Test
    void returns503WhenApiKeyMissing() {
        AiAssignmentSuggester suggester = new AiAssignmentSuggester(
                deepSeekReviewClient, jsonParser, properties("")
        );

        BusinessException exception = catchThrowableOfType(
                () -> suggester.suggest(request()),
                BusinessException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(exception.getCode()).isEqualTo(50300);
        assertThat(exception.getMessage()).isEqualTo("未配置 AI 服务");
        verifyNoInteractions(deepSeekReviewClient, jsonParser);
    }

    @Test
    void retriesOnceAndReturns502WhenOutputInvalidTwice() {
        AiAssignmentSuggester suggester = new AiAssignmentSuggester(
                deepSeekReviewClient, jsonParser, properties("test-key")
        );
        when(deepSeekReviewClient.chat(anyString(), anyString()))
                .thenReturn(new DeepSeekChatResponse("not-json", 10, 5));
        when(jsonParser.parse(anyString(), any()))
                .thenThrow(new IllegalArgumentException("模型输出不是合法 JSON"));

        BusinessException exception = catchThrowableOfType(
                () -> suggester.suggest(request()),
                BusinessException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(exception.getCode()).isEqualTo(50200);
        assertThat(exception.getMessage()).isEqualTo("AI 返回格式异常，请重试");
        verify(deepSeekReviewClient, times(2)).chat(anyString(), anyString());
        verify(jsonParser, times(2)).parse(anyString(), any());
    }

    private DeepSeekProperties properties(String apiKey) {
        DeepSeekProperties properties = new DeepSeekProperties();
        properties.setApiKey(apiKey);
        return properties;
    }

    private AiSuggestRequest request() {
        return new AiSuggestRequest(
                "字符串反转",
                "读取一行字符串，输出反转后的结果；空输入返回空字符串。",
                new BigDecimal("100"),
                "python"
        );
    }
}
