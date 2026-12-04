package com.wzj.pythonreview.controller;

import com.wzj.pythonreview.common.Result;
import com.wzj.pythonreview.dto.AiSuggestRequest;
import com.wzj.pythonreview.dto.AiSuggestResponse;
import com.wzj.pythonreview.dto.AssignmentDetailVO;
import com.wzj.pythonreview.dto.AssignmentSaveRequest;
import com.wzj.pythonreview.dto.AssignmentVO;
import com.wzj.pythonreview.dto.BatchPublishRequest;
import com.wzj.pythonreview.dto.BatchPublishResult;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.RubricItemDTO;
import com.wzj.pythonreview.dto.RubricItemSaveRequest;
import com.wzj.pythonreview.dto.TestCaseDTO;
import com.wzj.pythonreview.dto.TestCaseSaveRequest;
import com.wzj.pythonreview.security.LoginUser;
import com.wzj.pythonreview.service.AiAssignmentSuggester;
import com.wzj.pythonreview.service.AssignmentService;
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
@RequestMapping("/api/v1/assignments")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final AiAssignmentSuggester aiAssignmentSuggester;

    @GetMapping
    public Result<PageResult<AssignmentVO>> pageAssignments(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String status) {
        return Result.success(assignmentService.pageAssignments(
                loginUser.getUser().getId(), page, size, keyword, courseId, status
        ));
    }

    @PostMapping
    public Result<AssignmentVO> createAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                                 @Valid @RequestBody AssignmentSaveRequest request) {
        return Result.success(assignmentService.createAssignment(loginUser.getUser().getId(), request));
    }

    @GetMapping("/{id}")
    public Result<AssignmentDetailVO> getAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                                    @PathVariable Long id) {
        return Result.success(assignmentService.getAssignment(loginUser.getUser().getId(), id));
    }

    @PutMapping("/{id}")
    public Result<AssignmentVO> updateAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                                 @PathVariable Long id,
                                                 @Valid @RequestBody AssignmentSaveRequest request) {
        return Result.success(assignmentService.updateAssignment(loginUser.getUser().getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                         @PathVariable Long id) {
        assignmentService.deleteAssignment(loginUser.getUser().getId(), id);
        return Result.success();
    }

    @PostMapping("/{id}/publish")
    public Result<Void> publishAssignment(@AuthenticationPrincipal LoginUser loginUser,
                                          @PathVariable Long id) {
        assignmentService.publishAssignment(loginUser.getUser().getId(), id);
        return Result.success();
    }

    @PostMapping("/batch-publish")
    public Result<BatchPublishResult> batchPublish(@AuthenticationPrincipal LoginUser loginUser,
                                                   @Valid @RequestBody BatchPublishRequest request) {
        return Result.success(assignmentService.batchPublish(
                loginUser.getUser().getId(), request.ids()
        ));
    }

    @PostMapping("/ai-suggest")
    public Result<AiSuggestResponse> suggestRubrics(@Valid @RequestBody AiSuggestRequest request) {
        return Result.success(aiAssignmentSuggester.suggest(request));
    }

    @GetMapping("/{id}/rubrics")
    public Result<List<RubricItemDTO>> listRubrics(@AuthenticationPrincipal LoginUser loginUser,
                                                   @PathVariable Long id) {
        return Result.success(assignmentService.listRubrics(loginUser.getUser().getId(), id));
    }

    @PutMapping("/{id}/rubrics")
    public Result<Void> saveRubrics(@AuthenticationPrincipal LoginUser loginUser,
                                    @PathVariable Long id,
                                    @Valid @RequestBody RubricItemSaveRequest request) {
        assignmentService.saveRubrics(loginUser.getUser().getId(), id, request.items());
        return Result.success();
    }

    @GetMapping("/{id}/test-cases")
    public Result<List<TestCaseDTO>> listTestCases(@AuthenticationPrincipal LoginUser loginUser,
                                                   @PathVariable Long id) {
        return Result.success(assignmentService.listTestCases(loginUser.getUser().getId(), id));
    }

    @PutMapping("/{id}/test-cases")
    public Result<Void> saveTestCases(@AuthenticationPrincipal LoginUser loginUser,
                                      @PathVariable Long id,
                                      @Valid @RequestBody TestCaseSaveRequest request) {
        assignmentService.saveTestCases(loginUser.getUser().getId(), id, request.items());
        return Result.success();
    }
}