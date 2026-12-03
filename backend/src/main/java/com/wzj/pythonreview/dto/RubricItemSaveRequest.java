package com.wzj.pythonreview.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RubricItemSaveRequest(
        @NotNull(message = "评分点列表不能为空")
        List<@Valid RubricItemDTO> items
) {
}
