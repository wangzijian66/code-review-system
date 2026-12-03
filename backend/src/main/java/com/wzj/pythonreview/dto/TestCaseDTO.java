package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TestCaseDTO(
        Long id,

        @NotBlank(message = "测试用例名称不能为空")
        @Size(max = 100, message = "测试用例名称不能超过 100 位")
        String name,

        String inputData,

        @NotNull(message = "期望输出不能为空")
        String expectedOutput,

        @NotNull(message = "测试用例分值不能为空")
        @DecimalMin(value = "0.01", message = "测试用例分值必须大于 0")
        @Digits(integer = 4, fraction = 2, message = "测试用例分值最多 2 位小数")
        BigDecimal score,

        @NotNull(message = "请选择是否隐藏测试用例")
        Boolean hidden,

        @NotNull(message = "测试用例排序不能为空")
        @Min(value = 1, message = "测试用例排序从 1 开始")
        Integer sortOrder
) {
}
