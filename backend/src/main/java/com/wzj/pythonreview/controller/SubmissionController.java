package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.RunResultVO;
import com.wzj.pythonreview.dto.SubmissionCreateResult;
import com.wzj.pythonreview.dto.SubmissionRequest;
import com.wzj.pythonreview.dto.SubmissionStatusVO;
import com.wzj.pythonreview.dto.SubmissionVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.SubmissionJudgeService;
import com.wzj.pythonreview.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;
    private final SubmissionJudgeService submissionJudgeService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<SubmissionCreateResult> submitFile(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam Long assignmentId,
            @RequestPart("file") MultipartFile file) {
        SubmissionCreateResult result = submissionService.createFromFile(
                loginUser.getUser().getId(), assignmentId, file
        );
        submissionJudgeService.judgeAsync(result.submissionId());
        return Result.success(result);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<SubmissionCreateResult> submitJson(
            @AuthenticationPrincipal LoginUser loginUser,
            @Valid @RequestBody SubmissionRequest request) {
        SubmissionCreateResult result = submissionService.createFromJson(
                loginUser.getUser().getId(), request
        );
        submissionJudgeService.judgeAsync(result.submissionId());
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<SubmissionVO> getSubmission(@AuthenticationPrincipal LoginUser loginUser,
                                              @PathVariable Long id) {
        return Result.success(submissionService.getSubmission(
                loginUser.getUser().getId(), loginUser.getRoleCode(), id
        ));
    }

    @GetMapping("/{id}/status")
    public Result<SubmissionStatusVO> getStatus(@AuthenticationPrincipal LoginUser loginUser,
                                                @PathVariable Long id) {
        return Result.success(submissionService.getStatus(
                loginUser.getUser().getId(), loginUser.getRoleCode(), id
        ));
    }

    @GetMapping("/{id}/results")
    public Result<List<RunResultVO>> getResults(@AuthenticationPrincipal LoginUser loginUser,
                                                @PathVariable Long id) {
        return Result.success(submissionService.getResults(
                loginUser.getUser().getId(), loginUser.getRoleCode(), id
        ));
    }

    @GetMapping
    public Result<PageResult<SubmissionVO>> pageSubmissions(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long assignmentId,
            @RequestParam(required = false) Long studentId) {
        return Result.success(submissionService.pageSubmissions(
                loginUser.getUser().getId(), loginUser.getRoleCode(),
                assignmentId, studentId, page, size
        ));
    }

    @PostMapping("/{id}/rejudge")
    public Result<Void> rejudge(@AuthenticationPrincipal LoginUser loginUser,
                                @PathVariable Long id) {
        submissionService.rejudge(loginUser.getUser().getId(), id);
        submissionJudgeService.judgeAsync(id);
        return Result.success();
    }
}