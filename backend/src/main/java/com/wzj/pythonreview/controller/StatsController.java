package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.StudentStatsVO;
import com.wzj.pythonreview.dto.TeacherStatsVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/teacher")
    public Result<TeacherStatsVO> teacherStats(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.success(statsService.teacherStats(loginUser.getUser().getId()));
    }

    @GetMapping("/student")
    public Result<StudentStatsVO> studentStats(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.success(statsService.studentStats(loginUser.getUser().getId()));
    }
}
