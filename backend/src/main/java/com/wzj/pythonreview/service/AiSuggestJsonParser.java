package com.wzj.pythonreview.service;

import com.wzj.pythonreview.dto.AiSuggestResponse;
import com.wzj.pythonreview.dto.AiSuggestRubric;
import com.wzj.pythonreview.dto.AiSuggestTestCase;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 解析并校验 AI 生成的评分点/测试用例草稿。
 * 与 AiReviewJsonParser 独立实现，避免评阅与配合作业生成相互影响。
 */
@Component
public class AiSuggestJsonParser {

    private static final Set<String> RUBRIC_TYPES = Set.of("FUNCTION", "AI", "MANUAL");
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");
    private static final int MIN_RUBRICS = 3;
    private static final int MAX_RUBRICS = 6;
    private static final int MIN_TEST_CASES = 5;
    private static final int MAX_TEST_CASES = 10;
    private static final int MIN_HIDDEN_TEST_CASES = 2;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiSuggestResponse parse(String content, BigDecimal totalScore) {
        if (totalScore == null || totalScore.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("作业总分必须大于 0");
        }
        JsonNode root = readObject(content);

        JsonNode rubricNodes = requireArray(root, "rubrics");
        if (rubricNodes.size() < MIN_RUBRICS || rubricNodes.size() > MAX_RUBRICS) {
            throw new IllegalArgumentException("评分点数量必须为 3-6 个");
        }

        List<AiSuggestRubric> rubrics = new ArrayList<>();
        BigDecimal rubricSum = BigDecimal.ZERO;
        BigDecimal functionSum = BigDecimal.ZERO;
        for (int index = 0; index < rubricNodes.size(); index++) {
            JsonNode node = requireObject(rubricNodes.get(index), "rubrics");
            String name = requireText(node, "name");
            String type = requireText(node, "type").toUpperCase(Locale.ROOT);
            if (!RUBRIC_TYPES.contains(type)) {
                throw new IllegalArgumentException("评分点类型只能是 FUNCTION、AI 或 MANUAL");
            }
            BigDecimal score = requirePositiveDecimal(node, "score");
            rubrics.add(new AiSuggestRubric(name, optionalText(node.get("description")), type, score, index + 1));
            rubricSum = rubricSum.add(score);
            if ("FUNCTION".equals(type)) {
                functionSum = functionSum.add(score);
            }
        }
        if (rubricSum.subtract(totalScore).abs().compareTo(TOLERANCE) > 0) {
            throw new IllegalArgumentException("评分点分值合计 " + stripTrailingZeros(rubricSum)
                    + " 分与作业总分 " + stripTrailingZeros(totalScore) + " 分不一致");
        }

        JsonNode testCaseNodes = requireArray(root, "testCases");
        if (testCaseNodes.size() < MIN_TEST_CASES || testCaseNodes.size() > MAX_TEST_CASES) {
            throw new IllegalArgumentException("测试用例数量必须为 5-10 条");
        }

        List<AiSuggestTestCase> testCases = new ArrayList<>();
        BigDecimal testCaseSum = BigDecimal.ZERO;
        int hiddenCount = 0;
        for (int index = 0; index < testCaseNodes.size(); index++) {
            JsonNode node = requireObject(testCaseNodes.get(index), "testCases");
            String name = requireText(node, "name");
            String expectedOutput = requireTextValue(node, "expectedOutput");
            BigDecimal score = requirePositiveDecimal(node, "score");
            boolean hidden = optionalBoolean(node.get("hidden"));
            testCases.add(new AiSuggestTestCase(
                    name,
                    optionalText(node.get("inputData")),
                    expectedOutput,
                    score,
                    hidden,
                    index + 1
            ));
            testCaseSum = testCaseSum.add(score);
            if (hidden) {
                hiddenCount++;
            }
        }
        if (hiddenCount < MIN_HIDDEN_TEST_CASES) {
            throw new IllegalArgumentException("测试用例至少需要 2 条隐藏用例");
        }
        if (testCaseSum.subtract(functionSum).compareTo(TOLERANCE) > 0) {
            throw new IllegalArgumentException("测试用例分值合计 " + stripTrailingZeros(testCaseSum)
                    + " 分超过 FUNCTION 评分点合计 " + stripTrailingZeros(functionSum) + " 分");
        }

        return new AiSuggestResponse(rubrics, testCases, readWarnings(root));
    }

    private List<String> readWarnings(JsonNode root) {
        List<String> warnings = new ArrayList<>();
        JsonNode node = root.get("warnings");
        if (node == null || !node.isArray()) {
            return warnings;
        }
        for (JsonNode item : node) {
            if (item != null && item.isTextual()) {
                String value = item.asText().strip();
                if (!value.isEmpty()) {
                    warnings.add(value);
                }
            }
        }
        return warnings;
    }

    private JsonNode readObject(String content) {
        String json = extractJson(content);
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException("模型输出不是 JSON 对象");
            }
            return root;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("模型输出不是合法 JSON：" + exception.getMessage());
        }
    }

    private String extractJson(String content) {
        String text = content == null ? "" : content.strip();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("模型输出中未找到 JSON 对象");
        }
        return text.substring(start, end + 1);
    }

    private JsonNode requireObject(JsonNode node, String field) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException(field + " 中存在非对象元素");
        }
        return node;
    }

    private JsonNode requireArray(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            throw new IllegalArgumentException(field + " 必须是数组");
        }
        return node;
    }

    private String requireText(JsonNode node, String field) {
        String value = requireTextValue(node, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        return value;
    }

    private String requireTextValue(JsonNode node, String field) {
        JsonNode valueNode = node.get(field);
        if (valueNode == null || valueNode.isNull()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        return valueNode.asText("");
    }

    private BigDecimal requirePositiveDecimal(JsonNode node, String field) {
        JsonNode valueNode = node.get(field);
        if (valueNode == null || !valueNode.isNumber()) {
            throw new IllegalArgumentException(field + " 必须是数字");
        }
        BigDecimal value = valueNode.decimalValue();
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(field + " 必须大于 0");
        }
        return value;
    }

    private String optionalText(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText("").strip();
        return value.isEmpty() ? null : value;
    }

    private boolean optionalBoolean(JsonNode node) {
        if (node == null || node.isNull()) {
            return false;
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        return "true".equalsIgnoreCase(node.asText(""));
    }

    private String stripTrailingZeros(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
