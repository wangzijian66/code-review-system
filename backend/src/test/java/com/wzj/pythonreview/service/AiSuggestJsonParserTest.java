package com.wzj.pythonreview.service;

import com.wzj.pythonreview.dto.AiSuggestResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class AiSuggestJsonParserTest {

    private final AiSuggestJsonParser parser = new AiSuggestJsonParser();

    @Test
    void parsesValidJson() {
        AiSuggestResponse response = parser.parse(validJson(), new BigDecimal("100"));

        assertThat(response.rubrics()).hasSize(3);
        assertThat(response.rubrics().get(0).type()).isEqualTo("FUNCTION");
        assertThat(response.rubrics().get(0).sortOrder()).isEqualTo(1);
        assertThat(response.testCases()).hasSize(5);
        assertThat(response.testCases()).filteredOn(item -> Boolean.TRUE.equals(item.hidden())).hasSize(2);
        assertThat(response.warnings()).containsExactly("题目未说明空输入处理，已按返回空字符串生成");
    }

    @Test
    void parsesJsonWrappedInMarkdownFence() {
        String content = "```json\n" + validJson() + "\n```";

        AiSuggestResponse response = parser.parse(content, new BigDecimal("100"));

        assertThat(response.rubrics()).hasSize(3);
        assertThat(response.testCases()).hasSize(5);
    }

    @Test
    void rejectsMissingField() {
        String content = validJson().replace("\"type\": \"FUNCTION\", ", "");

        IllegalArgumentException exception = catchThrowableOfType(
                () -> parser.parse(content, new BigDecimal("100")),
                IllegalArgumentException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getMessage()).contains("type");
    }

    @Test
    void rejectsRubricSumMismatch() {
        String content = validJson().replace("\"score\": 60", "\"score\": 50");

        IllegalArgumentException exception = catchThrowableOfType(
                () -> parser.parse(content, new BigDecimal("100")),
                IllegalArgumentException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getMessage()).contains("评分点分值合计").contains("不一致");
    }

    private String validJson() {
        return """
                {
                  "rubrics": [
                    {"name": "功能实现", "description": "核心功能", "type": "FUNCTION", "score": 60, "sortOrder": 1},
                    {"name": "代码规范", "description": "可读性", "type": "MANUAL", "score": 25, "sortOrder": 2},
                    {"name": "综合应用", "description": "异常处理", "type": "AI", "score": 15, "sortOrder": 3}
                  ],
                  "testCases": [
                    {"name": "正常输入", "inputData": "abc", "expectedOutput": "cba", "score": 10, "hidden": false, "sortOrder": 1},
                    {"name": "边界-单字符", "inputData": "a", "expectedOutput": "a", "score": 10, "hidden": false, "sortOrder": 2},
                    {"name": "边界-空输入", "inputData": "", "expectedOutput": "", "score": 10, "hidden": true, "sortOrder": 3},
                    {"name": "异常-含空格", "inputData": "a b", "expectedOutput": "b a", "score": 10, "hidden": true, "sortOrder": 4},
                    {"name": "异常-中文", "inputData": "你好", "expectedOutput": "好你", "score": 10, "hidden": false, "sortOrder": 5}
                  ],
                  "warnings": ["题目未说明空输入处理，已按返回空字符串生成"]
                }
                """;
    }
}
