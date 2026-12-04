package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record AiSuggestTestCase(
        String name,
        String inputData,
        String expectedOutput,
        BigDecimal score,
        Boolean hidden,
        Integer sortOrder
) {
}
