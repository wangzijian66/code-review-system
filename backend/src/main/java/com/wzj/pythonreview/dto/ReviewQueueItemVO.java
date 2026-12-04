package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record ReviewQueueItemVO(
        Long submissionId,
        Long studentId,
        String studentName,
        String studentNo,
        Long assignmentId,
        String assignmentTitle,
        BigDecimal functionalScore,
        BigDecimal aiScore,
        BigDecimal riskScore,
        String triggerReason,
        String submittedAt
) {
}