package com.wzj.pythonreview.dto;

import java.util.List;

public record ReviewDetailVO(
        SubmissionVO submission,
        List<RunResultVO> runResults,
        AiReviewVO aiReview,
        List<RubricItemDTO> rubricItems,
        List<ReviewHistoryVO> reviewHistory
) {
}