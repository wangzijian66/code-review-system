package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record StudentIdsRequest(
        @NotEmpty(message = "请选择要添加的学生")
        List<@NotNull(message = "学生 ID 不能为空") Long> studentIds
) {
}
