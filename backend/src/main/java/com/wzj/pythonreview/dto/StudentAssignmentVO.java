package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record StudentAssignmentVO(
        Long id,
        String courseName,
        String title,
        String deadline,
        BigDecimal totalScore,
        String status,
        long mySubmissionCount,
        BigDecimal myBestScore,
        boolean canSubmit,
        long remainingSeconds
) {
}
