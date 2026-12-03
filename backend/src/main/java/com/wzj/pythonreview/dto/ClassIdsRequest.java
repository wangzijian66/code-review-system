package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ClassIdsRequest(
        @NotEmpty(message = "请选择要绑定的班级")
        List<@NotNull(message = "班级 ID 不能为空") Long> classIds
) {
}
