package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CourseSaveRequest(
        @NotBlank(message = "课程编码不能为空")
        @Size(min = 2, max = 32, message = "课程编码长度应为 2~32 位")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "课程编码只能包含字母、数字、下划线和短横线")
        String code,

        @NotBlank(message = "课程名称不能为空")
        @Size(min = 2, max = 100, message = "课程名称长度应为 2~100 位")
        String name,

        @Size(max = 1000, message = "课程描述不能超过 1000 字")
        String description,

        @Pattern(regexp = "^(ACTIVE|ARCHIVED)$", message = "课程状态只能是 ACTIVE 或 ARCHIVED")
        String status
) {
}
