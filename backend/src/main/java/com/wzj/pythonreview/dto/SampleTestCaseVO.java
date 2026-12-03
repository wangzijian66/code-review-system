package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record SampleTestCaseVO(
        String name,
        String inputData,
        String expectedOutput,
        BigDecimal score
) {
}
