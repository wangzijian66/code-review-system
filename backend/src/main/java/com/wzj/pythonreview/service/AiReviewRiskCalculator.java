package com.wzj.pythonreview.service;

import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedDimension;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class AiReviewRiskCalculator {

    private static final BigDecimal EXECUTION_WEIGHT = new BigDecimal("0.35");
    private static final BigDecimal CONFLICT_WEIGHT = new BigDecimal("0.30");
    private static final BigDecimal EVIDENCE_WEIGHT = new BigDecimal("0.20");
    private static final BigDecimal UNCERTAINTY_WEIGHT = new BigDecimal("0.15");

    public BigDecimal calculate(Submission submission, List<RunResult> runResults,
                                List<ParsedDimension> dimensions, BigDecimal confidence) {
        BigDecimal execution = executionFailure(submission, runResults) ? BigDecimal.ONE : BigDecimal.ZERO;
        BigDecimal conflict = conflict(dimensions, runResults) ? BigDecimal.ONE : BigDecimal.ZERO;
        BigDecimal evidence = evidenceMissingRatio(dimensions);
        BigDecimal uncertainty = BigDecimal.ONE.subtract(clamp(confidence));

        BigDecimal risk = execution.multiply(EXECUTION_WEIGHT)
                .add(conflict.multiply(CONFLICT_WEIGHT))
                .add(evidence.multiply(EVIDENCE_WEIGHT))
                .add(uncertainty.multiply(UNCERTAINTY_WEIGHT));
        return clamp(risk).setScale(3, RoundingMode.HALF_UP);
    }

    private boolean executionFailure(Submission submission, List<RunResult> runResults) {
        if (submission != null && "FAILED".equals(submission.getStatus())) {
            return true;
        }
        return runResults.stream().anyMatch(item -> "TIMEOUT".equals(item.getStatus())
                || "ERROR".equals(item.getStatus()));
    }

    private boolean conflict(List<ParsedDimension> dimensions, List<RunResult> runResults) {
        if (dimensions.isEmpty() || runResults.isEmpty()) {
            return false;
        }
        boolean anyFailed = runResults.stream().anyMatch(item -> !"PASSED".equals(item.getStatus()));
        boolean allPassed = runResults.stream().allMatch(item -> "PASSED".equals(item.getStatus()));
        boolean allFullScore = dimensions.stream().allMatch(item -> item.fullScore() != null
                && item.fullScore().compareTo(BigDecimal.ZERO) > 0
                && item.score() != null
                && item.score().compareTo(item.fullScore()) >= 0);
        boolean allZeroScore = dimensions.stream().allMatch(item -> item.score() == null
                || item.score().compareTo(BigDecimal.ZERO) <= 0);

        if (anyFailed && allFullScore) {
            return true;
        }
        return allPassed && allZeroScore;
    }

    private BigDecimal evidenceMissingRatio(List<ParsedDimension> dimensions) {
        if (dimensions.isEmpty()) {
            return BigDecimal.ONE;
        }
        long missing = dimensions.stream()
                .filter(item -> item.evidence() == null || item.evidence().isBlank())
                .count();
        return BigDecimal.valueOf(missing)
                .divide(BigDecimal.valueOf(dimensions.size()), 6, RoundingMode.HALF_UP);
    }

    private BigDecimal clamp(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (value.compareTo(BigDecimal.ONE) > 0) {
            return BigDecimal.ONE;
        }
        return value;
    }
}
