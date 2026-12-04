package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record GradeVO(
        Long id,
        Long assignmentId,
        String assignmentTitle,
        Long studentId,
        String studentName,
        String studentNo,
        Long submissionId,
        String courseName,
        BigDecimal functionalScore,
        BigDecimal aiScore,
        BigDecimal score,
        String comment,
        Integer attemptCount,
        boolean published,
        String publishedAt
) {
}