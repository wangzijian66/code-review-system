package com.wzj.pythonreview.service;

import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedDimension;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiReviewRiskCalculatorTest {

    private final AiReviewRiskCalculator calculator = new AiReviewRiskCalculator();

    @Test
    void executionFailureAddsExecutionWeight() {
        BigDecimal risk = calculator.calculate(
                submission("FAILED"),
                List.of(),
                List.of(),
                new BigDecimal("1.0")
        );

        // 0.35 执行异常 + 0.20 证据缺失（无评分维度）
        assertThat(risk).isEqualByComparingTo("0.550");
    }

    @Test
    void timeoutRunResultIsTreatedAsExecutionFailure() {
        BigDecimal risk = calculator.calculate(
                submission("SUCCESS"),
                List.of(runResult("TIMEOUT")),
                List.of(),
                new BigDecimal("1.0")
        );

        assertThat(risk).isGreaterThanOrEqualTo(new BigDecimal("0.35"));
    }

    @Test
    void conflictDetectedWhenTestsFailButAiGivesFullScore() {
        BigDecimal risk = calculator.calculate(
                submission("SUCCESS"),
                List.of(runResult("FAILED")),
                List.of(dimension("10", "10", "n = 0")),
                new BigDecimal("1.0")
        );

        assertThat(risk).isEqualByComparingTo("0.300");
    }

    @Test
    void conflictDetectedWhenTestsPassButAiGivesZero() {
        BigDecimal risk = calculator.calculate(
                submission("SUCCESS"),
                List.of(runResult("PASSED")),
                List.of(dimension("0", "10", "循环边界")),
                new BigDecimal("1.0")
        );

        assertThat(risk).isEqualByComparingTo("0.300");
    }

    @Test
    void missingEvidenceRaisesRiskProportionally() {
        BigDecimal risk = calculator.calculate(
                submission("SUCCESS"),
                List.of(),
                List.of(dimension("8", "10", "a + b"), dimension("7", "10", " ")),
                new BigDecimal("1.0")
        );

        // 二分之一的评分维度缺少证据：0.20 * 0.5
        assertThat(risk).isEqualByComparingTo("0.100");
    }

    @Test
    void lowConfidenceRaisesUncertainty() {
        BigDecimal risk = calculator.calculate(
                submission("SUCCESS"),
                List.of(),
                List.of(),
                new BigDecimal("0.5")
        );

        // 0.20 证据缺失 + 0.15 * 0.5 不确定度
        assertThat(risk).isEqualByComparingTo("0.275");
    }

    @Test
    void highRiskScenarioReachesReviewThreshold() {
        BigDecimal risk = calculator.calculate(
                submission("FAILED"),
                List.of(runResult("FAILED")),
                List.of(dimension("10", "10", ""), dimension("10", "10", "代码片段")),
                new BigDecimal("0.2")
        );

        assertThat(risk).isGreaterThanOrEqualTo(new BigDecimal("0.6"));
    }

    private Submission submission(String status) {
        Submission submission = new Submission();
        submission.setStatus(status);
        return submission;
    }

    private RunResult runResult(String status) {
        RunResult result = new RunResult();
        result.setStatus(status);
        return result;
    }

    private ParsedDimension dimension(String score, String fullScore, String evidence) {
        return new ParsedDimension(
                1L,
                "功能测试",
                new BigDecimal(score),
                new BigDecimal(fullScore),
                "说明",
                evidence
        );
    }
}
