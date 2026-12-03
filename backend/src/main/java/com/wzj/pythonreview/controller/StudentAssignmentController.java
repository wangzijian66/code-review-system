package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.StudentAssignmentDetailVO;
import com.wzj.pythonreview.dto.StudentAssignmentVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.StudentAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/assignments")
@RequiredArgsConstructor
public class StudentAssignmentController {

    private final StudentAssignmentService studentAssignmentService;

    @GetMapping
    public Result<PageResult<StudentAssignmentVO>> pageAssignments(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status) {
        return Result.success(studentAssignmentService.pageAssignments(
                loginUser.getUser().getId(), page, size, status
        ));
    }

    @GetMapping("/{id}")
    public Result<StudentAssignmentDetailVO> getAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                                           @PathVariable Long id) {
        return Result.success(studentAssignmentService.getAssignment(loginUser.getUser().getId(), id));
    }
}