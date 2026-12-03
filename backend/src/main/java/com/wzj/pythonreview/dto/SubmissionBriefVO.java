package com.wzj.pythonreview.dto;

public record SubmissionBriefVO(
        Long id,
        Integer attemptNo,
        String status,
        String submittedAt
) {
}
