package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record ReviewSubmitResult(
        Long gradeId,
        BigDecimal finalScore
) {
}