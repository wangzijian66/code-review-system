package com.wzj.pythonreview.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ReviewSubmitRequest(

        @NotEmpty(message = "评分点分数不能为空")
        @Valid
        List<ReviewScoreItem> items,

        // 兼容字段：服务端始终按评分点合计计算最终分；仅当传入值与计算值不一致时拒绝
        @DecimalMin(value = "0", message = "最终总分不能小于 0")
        @Digits(integer = 4, fraction = 2, message = "最终总分最多 2 位小数")
        BigDecimal finalScore,

        @Size(max = 2000, message = "评语不能超过 2000 字")
        String comment,

        @NotBlank(message = "请选择复核决策")
        @Pattern(regexp = "^(APPROVED|MODIFIED)$", message = "复核决策只能是 APPROVED 或 MODIFIED")
        String decision
) {

    public record ReviewScoreItem(

            @NotNull(message = "评分点 ID 不能为空")
            Long rubricItemId,

            @NotNull(message = "评分点分数不能为空")
            @DecimalMin(value = "0", message = "评分点分数不能小于 0")
            @Digits(integer = 4, fraction = 2, message = "评分点分数最多 2 位小数")
            BigDecimal score
    ) {
    }
}