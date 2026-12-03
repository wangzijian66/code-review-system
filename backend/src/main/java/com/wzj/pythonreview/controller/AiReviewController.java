package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.AiReviewTriggerVO;
import com.wzj.pythonreview.dto.AiReviewVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.AiReviewService;
import com.wzj.pythonreview.service.AiReviewWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AiReviewController {

    private final AiReviewService aiReviewService;
    private final AiReviewWorker aiReviewWorker;

    @PostMapping("/submissions/{id}/ai-review")
    public Result<AiReviewTriggerVO> trigger(@AuthenticationPrincipal LoginUser loginUser,
                                             @PathVariable Long id) {
        AiReviewService.TriggerOutcome outcome = aiReviewService.trigger(
                loginUser.getUser().getId(), id
        );
        if (outcome.dispatch()) {
            aiReviewWorker.reviewAsync(outcome.aiReviewId());
        }
        return Result.success(new AiReviewTriggerVO(outcome.aiReviewId(), outcome.status()));
    }

    @GetMapping("/submissions/{id}/ai-review")
    public Result<AiReviewVO> getReview(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id) {
        return Result.success(aiReviewService.getReview(
                loginUser.getUser().getId(), loginUser.getRoleCode(), id
        ));
    }

    @GetMapping("/ai-reviews")
    public Result<PageResult<AiReviewVO>> pageReviews(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(aiReviewService.pageReviews(
                loginUser.getUser().getId(), status, page, size
        ));
    }
}
