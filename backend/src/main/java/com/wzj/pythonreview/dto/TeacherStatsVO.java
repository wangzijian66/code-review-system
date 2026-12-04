package com.wzj.pythonreview.dto;

import java.math.BigDecimal;

/**
 * 教师首页统计。
 */
public record TeacherStatsVO(
        long courseCount,
        long activeAssignmentCount,
        long pendingReviewCount,
        BigDecimal averageScore
) {
}
