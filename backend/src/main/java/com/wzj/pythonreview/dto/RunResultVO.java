package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record RunResultVO(
        Long id,
        Long testCaseId,
        String testCaseName,
        String status,
        String inputData,
        String expectedOutput,
        String actualOutput,
        String errorMessage,
        Integer timeMs,
        Integer memoryKb,
        boolean hidden,
        BigDecimal score
) {
}