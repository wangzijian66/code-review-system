package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.ClassSaveRequest;
import com.wzj.pythonreview.dto.ClassVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.StudentIdsRequest;
import com.wzj.pythonreview.dto.StudentVO;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.ClazzService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/classes")
@RequiredArgsConstructor
public class ClazzController {

    private final ClazzService clazzService;

    @GetMapping
    public Result<PageResult<ClassVO>> pageClasses(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.success(clazzService.pageClasses(
                loginUser.getUser().getId(), page, size, keyword
        ));
    }

    @PostMapping
    public Result<ClassVO> createClass(@AuthenticationPrincipal LoginUser loginUser,
                                       @Valid @RequestBody ClassSaveRequest request) {
        return Result.success(clazzService.createClass(loginUser.getUser().getId(), request));
    }

    @PutMapping("/{id}")
    public Result<ClassVO> updateClass(@AuthenticationPrincipal LoginUser loginUser,
                                       @PathVariable Long id,
                                       @Valid @RequestBody ClassSaveRequest request) {
        return Result.success(clazzService.updateClass(loginUser.getUser().getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteClass(@AuthenticationPrincipal LoginUser loginUser,
                                    @PathVariable Long id) {
        clazzService.deleteClass(loginUser.getUser().getId(), id);
        return Result.success();
    }

    @GetMapping("/{id}/students")
    public Result<PageResult<StudentVO>> pageClassStudents(
            @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.success(clazzService.pageClassStudents(
                loginUser.getUser().getId(), id, page, size, keyword
        ));
    }

    @PostMapping("/{id}/students")
    public Result<Void> addStudents(@AuthenticationPrincipal LoginUser loginUser,
                                    @PathVariable Long id,
                                    @Valid @RequestBody StudentIdsRequest request) {
        clazzService.addStudents(loginUser.getUser().getId(), id, request.studentIds());
        return Result.success();
    }

    @DeleteMapping("/{id}/students/{studentId}")
    public Result<Void> removeStudent(@AuthenticationPrincipal LoginUser loginUser,
                                      @PathVariable Long id,
                                      @PathVariable Long studentId) {
        clazzService.removeStudent(loginUser.getUser().getId(), id, studentId);
        return Result.success();
    }
}
