package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.StudentVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.ClazzService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentController {

    private final ClazzService clazzService;

    @GetMapping
    public Result<PageResult<StudentVO>> pageStudents(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long classId) {
        return Result.success(clazzService.pageStudents(
                loginUser.getUser().getId(), page, size, keyword, classId
        ));
    }
}
