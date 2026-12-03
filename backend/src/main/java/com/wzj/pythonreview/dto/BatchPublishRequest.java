package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BatchPublishRequest(
        @NotEmpty(message = "请选择要发布的作业")
        List<@NotNull(message = "作业 ID 不能为空") Long> ids
) {
}
