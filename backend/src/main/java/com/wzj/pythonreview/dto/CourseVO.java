package com.wzj.pythonreview.dto;

public record CourseVO(
        Long id,
        String code,
        String name,
        String description,
        String status,
        Long classCount,
        String createdAt
) {
}
