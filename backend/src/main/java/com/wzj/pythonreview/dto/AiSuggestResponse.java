package com.wzj.pythonreview.dto;

import java.util.List;

public record AiSuggestResponse(
        List<AiSuggestRubric> rubrics,
        List<AiSuggestTestCase> testCases,
        List<String> warnings
) {
}
