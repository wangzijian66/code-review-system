package com.wzj.pythonreview.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AssignmentSaveRequest(
        @NotNull(message = "请选择所属课程")
        Long courseId,

        @NotNull(message = "请选择目标班级")
        Long clazzId,

        @NotBlank(message = "作业标题不能为空")
        @Size(min = 2, max = 200, message = "作业标题长度应为 2~200 位")
        String title,

        @Size(max = 10000, message = "题目描述不能超过 10000 字")
        String description,

        @NotNull(message = "请选择截止时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime deadline,

        @NotNull(message = "请填写作业总分")
        @DecimalMin(value = "0.01", message = "作业总分必须大于 0")
        @Digits(integer = 4, fraction = 2, message = "作业总分最多 2 位小数")
        BigDecimal totalScore
) {
}
