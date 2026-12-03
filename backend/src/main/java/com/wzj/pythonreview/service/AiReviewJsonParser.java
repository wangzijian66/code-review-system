package com.wzj.pythonreview.service;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class AiReviewJsonParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ParsedAiResult parseGenerated(String content) {
        JsonNode root = readObject(content);
        String summary = requireText(root, "summary");
        JsonNode dimensionNodes = requireArray(root, "dimensions");
        JsonNode problemNodes = requireArray(root, "problems");

        List<ParsedDimension> dimensions = new ArrayList<>();
        for (JsonNode node : dimensionNodes) {
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("dimensions 中存在非对象元素");
            }
            dimensions.add(new ParsedDimension(
                    optionalLong(node.get("rubricItemId")),
                    requireText(node, "name"),
                    requireDecimal(node, "score"),
                    requireDecimal(node, "fullScore"),
                    requireText(node, "reason"),
                    requireEvidence(node)
            ));
        }

        List<ParsedProblem> problems = new ArrayList<>();
        for (JsonNode node : problemNodes) {
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("problems 中存在非对象元素");
            }
            problems.add(new ParsedProblem(
                    optionalInt(node.get("line")),
                    requireText(node, "severity").toUpperCase(Locale.ROOT),
                    requireText(node, "problem"),
                    requireText(node, "suggestion")
            ));
        }

        JsonNode confidenceNode = root.get("confidence");
        if (confidenceNode == null || !confidenceNode.isNumber()) {
            throw new IllegalArgumentException("confidence 必须是 0~1 的数字");
        }
        BigDecimal confidence = confidenceNode.decimalValue();
        if (confidence.compareTo(BigDecimal.ZERO) < 0 || confidence.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("confidence 必须在 0~1 之间");
        }

        return new ParsedAiResult(summary, dimensions, problems, confidence);
    }

    public ParsedAiResult parseStored(String json, BigDecimal confidenceFallback) {
        if (json == null || json.isBlank()) {
            return new ParsedAiResult("", List.of(), List.of(), confidenceFallback);
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root == null || !root.isObject()) {
                return new ParsedAiResult("", List.of(), List.of(), confidenceFallback);
            }

            String summary = text(root.get("summary"), "");
            List<ParsedDimension> dimensions = new ArrayList<>();
            JsonNode dimensionNodes = root.get("dimensions");
            if (dimensionNodes != null && dimensionNodes.isArray()) {
                for (JsonNode node : dimensionNodes) {
                    if (node == null || !node.isObject()) {
                        continue;
                    }
                    BigDecimal score = decimal(node.get("score"), BigDecimal.ZERO);
                    BigDecimal fullScore = decimal(node.get("fullScore"), null);
                    if (fullScore == null) {
                        fullScore = decimal(node.get("maxScore"), score);
                    }
                    dimensions.add(new ParsedDimension(
                            optionalLong(node.get("rubricItemId")),
                            text(node.get("name"), "未命名评分点"),
                            score,
                            fullScore,
                            text(node.get("reason"), ""),
                            text(node.get("evidence"), "")
                    ));
                }
            }

            List<ParsedProblem> problems = new ArrayList<>();
            JsonNode problemNodes = root.get("problems");
            if (problemNodes != null && problemNodes.isArray()) {
                for (JsonNode node : problemNodes) {
                    if (node == null || !node.isObject()) {
                        continue;
                    }
                    String severity = text(node.get("severity"), null);
                    if (severity == null || severity.isBlank()) {
                        severity = text(node.get("type"), "MINOR");
                    }
                    String problem = text(node.get("problem"), null);
                    if (problem == null || problem.isBlank()) {
                        problem = text(node.get("message"), "未提供问题描述");
                    }
                    String suggestion = text(node.get("suggestion"), "请结合教师评语进一步改进");
                    problems.add(new ParsedProblem(
                            optionalInt(node.get("line")),
                            severity.toUpperCase(Locale.ROOT),
                            problem,
                            suggestion
                    ));
                }
            }

            BigDecimal confidence = decimal(root.get("confidence"), confidenceFallback);
            return new ParsedAiResult(summary, dimensions, problems, confidence);
        } catch (RuntimeException exception) {
            return new ParsedAiResult("", List.of(), List.of(), confidenceFallback);
        }
    }

    public String write(ParsedAiResult result) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("summary", result.summary());

        List<Map<String, Object>> dimensions = new ArrayList<>();
        for (ParsedDimension dimension : result.dimensions()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rubricItemId", dimension.rubricItemId());
            item.put("name", dimension.name());
            item.put("score", dimension.score());
            item.put("fullScore", dimension.fullScore());
            item.put("reason", dimension.reason());
            item.put("evidence", dimension.evidence());
            dimensions.add(item);
        }
        root.put("dimensions", dimensions);

        List<Map<String, Object>> problems = new ArrayList<>();
        for (ParsedProblem problem : result.problems()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("line", problem.line());
            item.put("severity", problem.severity());
            item.put("problem", problem.problem());
            item.put("suggestion", problem.suggestion());
            problems.add(item);
        }
        root.put("problems", problems);
        root.put("confidence", result.confidence());
        return objectMapper.writeValueAsString(root);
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

    private JsonNode requireArray(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            throw new IllegalArgumentException(field + " 必须是数组");
        }
        return node;
    }

    private String requireText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        String value = node.asText();
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " 不能为空");
        }
        return value;
    }

    private String requireEvidence(JsonNode root) {
        JsonNode node = root.get("evidence");
        if (node == null) {
            throw new IllegalArgumentException("evidence 字段缺失");
        }
        return node.isNull() ? "" : node.asText();
    }

    private BigDecimal requireDecimal(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isNumber()) {
            throw new IllegalArgumentException(field + " 必须是数字");
        }
        BigDecimal value = node.decimalValue();
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(field + " 不能为负数");
        }
        return value;
    }

    private BigDecimal decimal(JsonNode node, BigDecimal fallback) {
        return node != null && node.isNumber() ? node.decimalValue() : fallback;
    }

    private String text(JsonNode node, String fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        String value = node.asText();
        return value == null || value.isBlank() ? fallback : value;
    }

    private Long optionalLong(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asLong();
        }
        String value = node.asText();
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Integer optionalInt(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asInt();
        }
        String value = node.asText();
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public record ParsedAiResult(
            String summary,
            List<ParsedDimension> dimensions,
            List<ParsedProblem> problems,
            BigDecimal confidence
    ) {
    }

    public record ParsedDimension(
            Long rubricItemId,
            String name,
            BigDecimal score,
            BigDecimal fullScore,
            String reason,
            String evidence
    ) {
    }

    public record ParsedProblem(
            Integer line,
            String severity,
            String problem,
            String suggestion
    ) {
    }
}
