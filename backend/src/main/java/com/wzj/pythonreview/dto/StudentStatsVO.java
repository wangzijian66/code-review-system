package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

/**
 * 学生首页统计。
 */
public record StudentStatsVO(
        long pendingAssignmentCount,
        long submittedCount,
        BigDecimal averageScore
) {
}
