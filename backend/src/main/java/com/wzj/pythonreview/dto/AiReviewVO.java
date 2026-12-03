package com.wzj.pythonreview.dto;

import java.math.BigDecimal;
import java.util.List;

public record AiReviewVO(
        Long id,
        Long submissionId,
        String model,
        String status,
        String summary,
        List<DimensionVO> dimensions,
        List<ProblemVO> problems,
        BigDecimal confidence,
        BigDecimal riskScore,
        Integer promptTokens,
        Integer completionTokens,
        BigDecimal cost,
        String createdAt
) {

    public record DimensionVO(
            Long rubricItemId,
            String name,
            BigDecimal score,
            BigDecimal fullScore,
            String reason,
            String evidence
    ) {
    }

    public record ProblemVO(
            Integer line,
            String severity,
            String problem,
            String suggestion
    ) {
    }
}
