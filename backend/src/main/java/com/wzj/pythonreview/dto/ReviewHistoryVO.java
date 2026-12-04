package com.wzj.pythonreview.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReviewHistoryVO(
        Long id,
        String teacherName,
        BigDecimal aiScoreSnapshot,
        BigDecimal finalScore,
        String comment,
        String decision,
        List<ScoreItem> items,
        String createdAt
) {

    public record ScoreItem(
            Long rubricItemId,
            BigDecimal score
    ) {
    }
}