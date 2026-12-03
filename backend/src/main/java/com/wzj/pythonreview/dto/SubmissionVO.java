package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record SubmissionVO(
        Long id,
        Long assignmentId,
        String assignmentTitle,
        Long studentId,
        String studentName,
        String studentNo,
        String fileName,
        String sourceCode,
        Integer attemptNo,
        String status,
        BigDecimal functionalScore,
        BigDecimal aiScore,
        BigDecimal finalScore,
        String submittedAt,
        String judgedAt
) {
}