package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RubricItemDTO(
        Long id,

        @NotBlank(message = "评分点名称不能为空")
        @Size(max = 100, message = "评分点名称不能超过 100 位")
        String name,

        @Size(max = 500, message = "评分说明不能超过 500 位")
        String description,

        @NotBlank(message = "请选择评分点类型")
        @Pattern(regexp = "^(FUNCTION|AI|MANUAL)$", message = "评分点类型只能是 FUNCTION、AI 或 MANUAL")
        String type,

        @NotNull(message = "评分点分值不能为空")
        @DecimalMin(value = "0.01", message = "评分点分值必须大于 0")
        @Digits(integer = 4, fraction = 2, message = "评分点分值最多 2 位小数")
        BigDecimal score,

        // 已废弃：仅为兼容旧数据/旧客户端保留，后端保存时统一写为 1.0000，不参与任何计算
        @DecimalMin(value = "0.0", message = "评分点权重不能小于 0")
        @DecimalMax(value = "1.0", message = "评分点权重不能大于 1")
        @Digits(integer = 1, fraction = 4, message = "评分点权重最多 4 位小数")
        BigDecimal weight,

        @NotNull(message = "评分点排序不能为空")
        @Min(value = 1, message = "评分点排序从 1 开始")
        Integer sortOrder
) {
}
