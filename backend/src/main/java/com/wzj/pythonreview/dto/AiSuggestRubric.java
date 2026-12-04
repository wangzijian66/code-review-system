package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

public record AiSuggestRubric(
        String name,
        String description,
        String type,
        BigDecimal score,
        Integer sortOrder
) {
}
