package com.wzj.pythonreview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubmissionRequest(
        @NotNull(message = "作业 ID 不能为空") Long assignmentId,
        String fileName,
        @NotBlank(message = "源码不能为空") String sourceCode
) {
}