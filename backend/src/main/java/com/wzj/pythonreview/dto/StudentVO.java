package com.wzj.pythonreview.dto;

public record StudentVO(
        Long id,
        String username,
        String realName,
        String studentNo,
        Long clazzId,
        String clazzName,
        String status
) {
}
