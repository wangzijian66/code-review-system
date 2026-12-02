package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.AssignmentVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.service.DemoAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/demo")
@RequiredArgsConstructor
public class DemoAssignmentController {

    private final DemoAssignmentService demoAssignmentService;

    @GetMapping("/assignments")
    public Result<PageResult<AssignmentVO>> assignments(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(demoAssignmentService.pageAssignments(page, size));
    }
}
