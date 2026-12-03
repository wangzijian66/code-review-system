package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record SubmissionStatusVO(
        Long id,
        String status,
        String progressMessage,
        BigDecimal functionalScore,
        String updatedAt
) {
}