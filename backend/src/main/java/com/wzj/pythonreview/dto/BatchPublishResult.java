package com.wzj.pythonreview.dto;

import java.util.List;

public record BatchPublishResult(
        int successCount,
        int failCount,
        List<String> errors
) {
}
