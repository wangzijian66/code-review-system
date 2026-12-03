package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClassSaveRequest(
        @NotBlank(message = "班级编码不能为空")
        @Size(min = 2, max = 32, message = "班级编码长度应为 2~32 位")
        String code,

        @NotBlank(message = "班级名称不能为空")
        @Size(min = 2, max = 100, message = "班级名称长度应为 2~100 位")
        String name,

        @Pattern(regexp = "^$|^\\d{4}$", message = "年级应为 4 位年份，如 2023")
        String grade
) {
}
