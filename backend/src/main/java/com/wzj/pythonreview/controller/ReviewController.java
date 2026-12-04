package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.ReviewDetailVO;
import com.wzj.pythonreview.dto.ReviewQueueItemVO;
import com.wzj.pythonreview.dto.ReviewSubmitRequest;
import com.wzj.pythonreview.dto.ReviewSubmitResult;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/queue")
    public Result<PageResult<ReviewQueueItemVO>> pageQueue(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long assignmentId,
            @RequestParam(required = false) String riskLevel) {
        return Result.success(reviewService.pageQueue(
                loginUser.getUser().getId(), assignmentId, riskLevel, page, size
        ));
    }

    @GetMapping("/{submissionId}")
    public Result<ReviewDetailVO> getDetail(@AuthenticationPrincipal LoginUser loginUser,
                                            @PathVariable Long submissionId) {
        return Result.success(reviewService.getDetail(loginUser.getUser().getId(), submissionId));
    }

    @PostMapping("/{submissionId}")
    public Result<ReviewSubmitResult> submit(@AuthenticationPrincipal LoginUser loginUser,
                                             @PathVariable Long submissionId,
                                             @Valid @RequestBody ReviewSubmitRequest request) {
        return Result.success(reviewService.submit(
                loginUser.getUser().getId(), submissionId, request
        ));
    }
}