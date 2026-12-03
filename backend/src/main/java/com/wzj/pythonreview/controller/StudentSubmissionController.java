package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.SubmissionVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/submissions")
@RequiredArgsConstructor
public class StudentSubmissionController {

    private final SubmissionService submissionService;

    @GetMapping
    public Result<PageResult<SubmissionVO>> pageMySubmissions(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long assignmentId) {
        return Result.success(submissionService.pageMySubmissions(
                loginUser.getUser().getId(), assignmentId, page, size
        ));
    }
}