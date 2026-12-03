package com.wzj.pythonreview.dto;

public record ClassVO(
        Long id,
        String code,
        String name,
        String grade,
        Long studentCount,
        String createdAt
) {
}
