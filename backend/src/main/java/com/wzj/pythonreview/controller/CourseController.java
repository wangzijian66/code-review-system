package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.ClassIdsRequest;
import com.wzj.pythonreview.dto.ClassVO;
import com.wzj.pythonreview.dto.CourseSaveRequest;
import com.wzj.pythonreview.dto.CourseVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.CourseService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public Result<PageResult<CourseVO>> pageCourses(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.success(courseService.pageCourses(
                loginUser.getUser().getId(), page, size, keyword
        ));
    }

    @PostMapping
    public Result<CourseVO> createCourse(@AuthenticationPrincipal LoginUser loginUser,
                                         @Valid @RequestBody CourseSaveRequest request) {
        return Result.success(courseService.createCourse(loginUser.getUser().getId(), request));
    }

    @PutMapping("/{id}")
    public Result<CourseVO> updateCourse(@AuthenticationPrincipal LoginUser loginUser,
                                         @PathVariable Long id,
                                         @Valid @RequestBody CourseSaveRequest request) {
        return Result.success(courseService.updateCourse(loginUser.getUser().getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteCourse(@AuthenticationPrincipal LoginUser loginUser,
                                     @PathVariable Long id) {
        courseService.deleteCourse(loginUser.getUser().getId(), id);
        return Result.success();
    }

    @GetMapping("/{id}/classes")
    public Result<List<ClassVO>> listBoundClasses(@AuthenticationPrincipal LoginUser loginUser,
                                                  @PathVariable Long id) {
        return Result.success(courseService.listBoundClasses(loginUser.getUser().getId(), id));
    }

    @PostMapping("/{id}/classes")
    public Result<Void> bindClasses(@AuthenticationPrincipal LoginUser loginUser,
                                    @PathVariable Long id,
                                    @Valid @RequestBody ClassIdsRequest request) {
        courseService.bindClasses(loginUser.getUser().getId(), id, request.classIds());
        return Result.success();
    }

    @DeleteMapping("/{id}/classes/{classId}")
    public Result<Void> unbindClass(@AuthenticationPrincipal LoginUser loginUser,
                                    @PathVariable Long id,
                                    @PathVariable Long classId) {
        courseService.unbindClass(loginUser.getUser().getId(), id, classId);
        return Result.success();
    }
}
