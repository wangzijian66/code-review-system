package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wzj.pythonreview.config.DeepSeekProperties;
import com.wzj.pythonreview.entity.AiReview;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.TestCase;
import com.wzj.pythonreview.mapper.AiReviewMapper;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedAiResult;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedDimension;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedProblem;
import com.wzj.pythonreview.service.DeepSeekReviewClient.DeepSeekChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReviewWorker {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");
    private static final int MAX_SOURCE_PROMPT_CHARS = 12000;
    private static final int MAX_DESCRIPTION_CHARS = 4000;
    private static final int MAX_CASE_VALUE_CHARS = 800;
    private static final int MAX_ERROR_MESSAGE_CHARS = 1000;
    private static final int MAX_PROMPT_TEST_CASES = 30;

    private final AiReviewMapper aiReviewMapper;
    private final SubmissionMapper submissionMapper;
    private final AssignmentMapper assignmentMapper;
    private final RubricItemMapper rubricItemMapper;
    private final TestCaseMapper testCaseMapper;
    private final RunResultMapper runResultMapper;
    private final DeepSeekReviewClient deepSeekReviewClient;
    private final AiReviewJsonParser jsonParser;
    private final AiReviewRiskCalculator riskCalculator;
    private final DeepSeekProperties properties;

    @Async("aiReviewExecutor")
    public void reviewAsync(Long aiReviewId) {
        review(aiReviewId);
    }

    public void review(Long aiReviewId) {
        AiReview review = aiReviewMapper.selectById(aiReviewId);
        if (review == null) {
            log.warn("Skip missing AI review {}", aiReviewId);
            return;
        }
        if (!"PENDING".equals(review.getStatus())) {
            log.info("Skip AI review {} with status {}", aiReviewId, review.getStatus());
            return;
        }
        markRunning(aiReviewId);

        int promptTokens = 0;
        int completionTokens = 0;
        try {
            Submission submission = submissionMapper.selectById(review.getSubmissionId());
            if (submission == null) {
                throw new IllegalStateException("提交记录不存在");
            }
            if (!"SUCCESS".equals(submission.getStatus())) {
                throw new IllegalStateException("判题未成功，无法进行 AI 评阅");
            }
            Assignment assignment = assignmentMapper.selectById(submission.getAssignmentId());
            if (assignment == null) {
                throw new IllegalStateException("作业不存在");
            }
            List<RubricItem> rubrics = rubricItemMapper.selectList(
                    Wrappers.<RubricItem>lambdaQuery()
                            .eq(RubricItem::getAssignmentId, assignment.getId())
                            .orderByAsc(RubricItem::getSortOrder)
                            .orderByAsc(RubricItem::getId)
            );
            List<TestCase> testCases = testCaseMapper.selectList(
                    Wrappers.<TestCase>lambdaQuery()
                            .eq(TestCase::getAssignmentId, assignment.getId())
                            .orderByAsc(TestCase::getSortOrder)
                            .orderByAsc(TestCase::getId)
            );
            List<RunResult> runResults = runResultMapper.selectList(
                    Wrappers.<RunResult>lambdaQuery()
                            .eq(RunResult::getSubmissionId, submission.getId())
                            .orderByAsc(RunResult::getId)
            );

            String systemPrompt = buildSystemPrompt();
            String userPrompt = buildUserPrompt(assignment, rubrics, testCases, runResults, submission);

            ParsedAiResult parsed = null;
            String lastParseError = null;
            for (int attempt = 1; attempt <= 2 && parsed == null; attempt++) {
                try {
                    DeepSeekChatResponse response = deepSeekReviewClient.chat(systemPrompt, userPrompt);
                    promptTokens += response.promptTokens();
                    completionTokens += response.completionTokens();
                    parsed = jsonParser.parseGenerated(response.content());
                } catch (DeepSeekException exception) {
                    throw exception;
                } catch (RuntimeException exception) {
                    lastParseError = exception.getMessage();
                    log.warn("AI review {} attempt {} output is invalid: {}", aiReviewId, attempt,
                            exception.getMessage());
                }
            }
            if (parsed == null) {
                throw new IllegalStateException("AI 输出解析失败：" + lastParseError);
            }

            ParsedAiResult normalized = normalize(parsed, rubrics);
            BigDecimal cost = calculateCost(promptTokens, completionTokens);
            BigDecimal riskScore = riskCalculator.calculate(
                    submission, runResults, normalized.dimensions(), normalized.confidence()
            );
            saveSuccess(aiReviewId, normalized, riskScore, promptTokens, completionTokens, cost);
            log.info("AI review {} succeeded, tokens={}/{}, risk={}",
                    aiReviewId, promptTokens, completionTokens, riskScore);
        } catch (Exception exception) {
            log.error("AI review {} failed: {}", aiReviewId, exception.getMessage(), exception);
            saveFailed(aiReviewId, promptTokens, completionTokens,
                    calculateCost(promptTokens, completionTokens), exception.getMessage());
        }
    }

    private ParsedAiResult normalize(ParsedAiResult parsed, List<RubricItem> rubrics) {
        Map<Long, RubricItem> byId = new HashMap<>();
        Map<String, RubricItem> byName = new HashMap<>();
        for (RubricItem rubric : rubrics) {
            byId.put(rubric.getId(), rubric);
            byName.put(normalizeName(rubric.getName()), rubric);
        }

        List<ParsedDimension> dimensions = new ArrayList<>();
        for (ParsedDimension dimension : parsed.dimensions()) {
            RubricItem rubric = dimension.rubricItemId() == null
                    ? null
                    : byId.get(dimension.rubricItemId());
            if (rubric == null) {
                rubric = byName.get(normalizeName(dimension.name()));
            }
            if (rubric == null) {
                dimensions.add(dimension);
                continue;
            }
            BigDecimal fullScore = safeScore(rubric.getScore());
            dimensions.add(new ParsedDimension(
                    rubric.getId(),
                    rubric.getName(),
                    clampScore(dimension.score(), fullScore),
                    fullScore,
                    dimension.reason(),
                    dimension.evidence()
            ));
        }
        return new ParsedAiResult(parsed.summary(), dimensions, parsed.problems(), parsed.confidence());
    }

    private String buildSystemPrompt() {
        return """
                你是一位严谨的高校 Python 编程作业评阅助手。请依据题目要求、评分点、学生源码和测试结果给出结构化评阅。
                只输出一个 JSON 对象，不要输出 Markdown、解释文字或代码围栏。
                JSON 结构：
                {"summary":"整体评价","dimensions":[{"rubricItemId":1,"name":"评分点名称","score":8.0,"fullScore":10.0,"reason":"评分理由","evidence":"第 3 行"}],"problems":[{"line":12,"severity":"MINOR","problem":"问题描述","suggestion":"改进建议"}],"confidence":0.86}
                要求：
                1. dimensions 必须覆盖所有评分点，rubricItemId 使用题目中给出的 ID，score 不得超过 fullScore。
                2. evidence 尽量引用具体代码行或代码片段；无法定位时输出空字符串。
                3. severity 只能是 BLOCKER、MAJOR、MINOR、SUGGESTION 之一。
                4. confidence 为 0~1 的数字。
                5. 不得编造未提供的测试结果或隐藏用例内容。
                """;
    }

    private String buildUserPrompt(Assignment assignment, List<RubricItem> rubrics,
                                   List<TestCase> testCases, List<RunResult> runResults,
                                   Submission submission) {
        Map<Long, RunResult> resultByTestCase = new HashMap<>();
        for (RunResult runResult : runResults) {
            resultByTestCase.put(runResult.getTestCaseId(), runResult);
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("【作业】").append(nullToDash(assignment.getTitle())).append('\n');
        prompt.append("【总分】").append(assignment.getTotalScore() == null ? "-" : assignment.getTotalScore())
                .append('\n');
        prompt.append("【题目要求】\n")
                .append(truncate(assignment.getDescription(), MAX_DESCRIPTION_CHARS))
                .append("\n\n");
        prompt.append("【评分点】\n");
        if (rubrics.isEmpty()) {
            prompt.append("（未配置评分点，请从功能正确性、代码质量、健壮性三个维度评价）\n");
        } else {
            for (RubricItem rubric : rubrics) {
                prompt.append("- id=").append(rubric.getId())
                        .append(" | 名称=").append(nullToDash(rubric.getName()))
                        .append(" | 类型=").append(nullToDash(rubric.getType()))
                        .append(" | 满分=").append(rubric.getScore() == null ? "-" : rubric.getScore())
                        .append(" | 描述=").append(nullToDash(rubric.getDescription()))
                        .append('\n');
            }
        }
        prompt.append("\n【学生源码】\n```python\n")
                .append(truncate(submission.getSourceCode(), MAX_SOURCE_PROMPT_CHARS))
                .append("\n```\n\n");
        prompt.append("【测试用例结果】\n");
        if (testCases.isEmpty()) {
            prompt.append("（无测试用例）\n");
        } else {
            int limit = Math.min(testCases.size(), MAX_PROMPT_TEST_CASES);
            for (int index = 0; index < limit; index++) {
                TestCase testCase = testCases.get(index);
                RunResult runResult = resultByTestCase.get(testCase.getId());
                boolean hidden = testCase.getHidden() != null && testCase.getHidden() == 1;
                prompt.append("- 用例").append(index + 1)
                        .append("「").append(nullToDash(testCase.getName())).append("」");
                if (hidden) {
                    prompt.append("（隐藏用例）");
                }
                prompt.append(": ")
                        .append(runResult == null ? "NOT_RUN" : runResult.getStatus())
                        .append('\n');
                if (!hidden) {
                    prompt.append("  输入：")
                            .append(truncate(testCase.getInputData(), MAX_CASE_VALUE_CHARS))
                            .append('\n');
                    prompt.append("  期望输出：")
                            .append(truncate(testCase.getExpectedOutput(), MAX_CASE_VALUE_CHARS))
                            .append('\n');
                    if (runResult != null) {
                        prompt.append("  实际输出：")
                                .append(truncate(runResult.getActualOutput(), MAX_CASE_VALUE_CHARS))
                                .append('\n');
                        if (StringUtils.hasText(runResult.getErrorMessage())) {
                            prompt.append("  错误信息：")
                                    .append(truncate(runResult.getErrorMessage(), MAX_CASE_VALUE_CHARS))
                                    .append('\n');
                        }
                    }
                }
            }
        }
        prompt.append("\n请按系统要求只输出 JSON。\n");
        return prompt.toString();
    }

    private void markRunning(Long aiReviewId) {
        LocalDateTime now = LocalDateTime.now();
        aiReviewMapper.update(null, Wrappers.<AiReview>lambdaUpdate()
                .eq(AiReview::getId, aiReviewId)
                .set(AiReview::getStatus, "RUNNING")
                .set(AiReview::getErrorMessage, null)
                .set(AiReview::getUpdatedAt, now));
    }

    private void saveSuccess(Long aiReviewId, ParsedAiResult result, BigDecimal riskScore,
                             int promptTokens, int completionTokens, BigDecimal cost) {
        LocalDateTime now = LocalDateTime.now();
        aiReviewMapper.update(null, Wrappers.<AiReview>lambdaUpdate()
                .eq(AiReview::getId, aiReviewId)
                .set(AiReview::getStatus, "SUCCESS")
                .set(AiReview::getResultJson, jsonParser.write(result))
                .set(AiReview::getConfidence, result.confidence())
                .set(AiReview::getRiskScore, riskScore)
                .set(AiReview::getPromptTokens, promptTokens)
                .set(AiReview::getCompletionTokens, completionTokens)
                .set(AiReview::getCost, cost)
                .set(AiReview::getErrorMessage, null)
                .set(AiReview::getUpdatedAt, now));
    }

    private void saveFailed(Long aiReviewId, int promptTokens, int completionTokens,
                            BigDecimal cost, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        aiReviewMapper.update(null, Wrappers.<AiReview>lambdaUpdate()
                .eq(AiReview::getId, aiReviewId)
                .set(AiReview::getStatus, "FAILED")
                .set(AiReview::getResultJson, null)
                .set(AiReview::getConfidence, null)
                .set(AiReview::getRiskScore, null)
                .set(AiReview::getPromptTokens, promptTokens)
                .set(AiReview::getCompletionTokens, completionTokens)
                .set(AiReview::getCost, cost)
                .set(AiReview::getErrorMessage, truncate(errorMessage, MAX_ERROR_MESSAGE_CHARS))
                .set(AiReview::getUpdatedAt, now));
    }

    private BigDecimal calculateCost(int promptTokens, int completionTokens) {
        BigDecimal inputPrice = properties.getInputPricePerMillionTokens() == null
                ? BigDecimal.ZERO
                : properties.getInputPricePerMillionTokens();
        BigDecimal outputPrice = properties.getOutputPricePerMillionTokens() == null
                ? BigDecimal.ZERO
                : properties.getOutputPricePerMillionTokens();
        BigDecimal inputCost = BigDecimal.valueOf(Math.max(promptTokens, 0))
                .multiply(inputPrice)
                .divide(ONE_MILLION, 6, RoundingMode.HALF_UP);
        BigDecimal outputCost = BigDecimal.valueOf(Math.max(completionTokens, 0))
                .multiply(outputPrice)
                .divide(ONE_MILLION, 6, RoundingMode.HALF_UP);
        return inputCost.add(outputCost).setScale(6, RoundingMode.HALF_UP);
    }

    private BigDecimal clampScore(BigDecimal score, BigDecimal fullScore) {
        BigDecimal safeFullScore = safeScore(fullScore);
        BigDecimal safe = score == null ? BigDecimal.ZERO : score;
        if (safe.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (safeFullScore.compareTo(BigDecimal.ZERO) > 0 && safe.compareTo(safeFullScore) > 0) {
            return safeFullScore;
        }
        return safe;
    }

    private BigDecimal safeScore(BigDecimal score) {
        return score == null ? BigDecimal.ZERO : score;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }

    private String truncate(String value, int maxChars) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxChars ? value : value.substring(0, maxChars) + "\n...（内容过长，已截断）";
    }

    private String nullToDash(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }
}
