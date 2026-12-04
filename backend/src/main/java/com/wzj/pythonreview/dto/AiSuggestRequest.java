package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AiSuggestRequest(
        @NotBlank(message = "作业标题不能为空")
        @Size(max = 200, message = "作业标题不能超过 200 位")
        String title,

        @NotBlank(message = "题目描述不能为空")
        @Size(min = 20, max = 10000, message = "题目描述需为 20~10000 字")
        String description,

        @NotNull(message = "作业总分不能为空")
        @DecimalMin(value = "0.01", message = "作业总分必须大于 0")
        @Digits(integer = 4, fraction = 2, message = "作业总分最多 2 位小数")
        BigDecimal totalScore,

        @Size(max = 20, message = "编程语言不能超过 20 位")
        String language
) {
}
