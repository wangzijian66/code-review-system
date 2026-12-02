package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record AssignmentVO(
        Long id,
        Long courseId,
        String courseName,
        Long clazzId,
        String clazzName,
        String title,
        String description,
        String deadline,
        BigDecimal totalScore,
        String status,
        Long submissionCount,
        String createdAt
) {
}
