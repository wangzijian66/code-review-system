package com.wzj.pythonreview.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TestCaseSaveRequest(
        @NotNull(message = "测试用例列表不能为空")
        @NotEmpty(message = "至少需要 1 条测试用例")
        List<@Valid TestCaseDTO> items
) {
}
