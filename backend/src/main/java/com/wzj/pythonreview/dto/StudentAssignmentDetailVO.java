package com.wzj.pythonreview.dto;

import java.math.BigDecimal;
import java.util.List;

public record StudentAssignmentDetailVO(
        Long id,
        String courseName,
        String title,
        String deadline,
        BigDecimal totalScore,
        String status,
        long mySubmissionCount,
        BigDecimal myBestScore,
        boolean canSubmit,
        long remainingSeconds,
        String description,
        List<RubricItemDTO> rubrics,
        List<SampleTestCaseVO> sampleTestCases,
        List<SubmissionBriefVO> mySubmissions
) {
}
