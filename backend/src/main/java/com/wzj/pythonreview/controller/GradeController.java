package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.GradeVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;

    @GetMapping
    public Result<PageResult<GradeVO>> pageGrades(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long assignmentId) {
        return Result.success(gradeService.pageGrades(
                loginUser.getUser().getId(), assignmentId, page, size
        ));
    }

    @GetMapping("/my")
    public Result<PageResult<GradeVO>> pageMyGrades(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(gradeService.pageMyGrades(
                loginUser.getUser().getId(), page, size
        ));
    }

    @PostMapping("/{id}/publish")
    public Result<Void> publish(@AuthenticationPrincipal LoginUser loginUser,
                                @PathVariable Long id) {
        gradeService.publish(loginUser.getUser().getId(), id);
        return Result.success();
    }
}