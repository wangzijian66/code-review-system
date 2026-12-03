package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.RunResultVO;
import com.wzj.pythonreview.dto.SubmissionCreateResult;
import com.wzj.pythonreview.dto.SubmissionRequest;
import com.wzj.pythonreview.dto.SubmissionStatusVO;
import com.wzj.pythonreview.dto.SubmissionVO;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.entity.TestCase;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final int MAX_SOURCE_BYTES = 1024 * 1024;
    private static final String TEACHER = "TEACHER";
    private static final String STUDENT = "STUDENT";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String PENDING = "PENDING";

    private final SubmissionMapper submissionMapper;
    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;
    private final TestCaseMapper testCaseMapper;
    private final RunResultMapper runResultMapper;

    @Transactional
    public SubmissionCreateResult createFromFile(Long studentId, Long assignmentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请上传 .py 文件");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".py")) {
            throw BusinessException.badRequest("仅支持 .py 文件");
        }
        if (file.getSize() > MAX_SOURCE_BYTES) {
            throw BusinessException.badRequest("源码不能超过 1 MB");
        }
        try {
            String sourceCode = new String(file.getBytes(), StandardCharsets.UTF_8);
            return createSubmission(studentId, assignmentId, sanitizeFileName(originalName), sourceCode);
        } catch (IOException exception) {
            throw BusinessException.badRequest("读取上传文件失败");
        }
    }

    @Transactional
    public SubmissionCreateResult createSubmission(Long studentId, Long assignmentId,
                                                   String fileName, String sourceCode) {
        requireSubmittableAssignment(studentId, assignmentId);
        if (sourceCode == null || sourceCode.isBlank()) {
            throw BusinessException.badRequest("源码不能为空");
        }
        if (sourceCode.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
            throw BusinessException.badRequest("源码不能超过 1 MB");
        }

        Submission latest = submissionMapper.selectOne(
                Wrappers.<Submission>lambdaQuery()
                        .select(Submission::getId, Submission::getAttemptNo)
                        .eq(Submission::getAssignmentId, assignmentId)
                        .eq(Submission::getStudentId, studentId)
                        .orderByDesc(Submission::getAttemptNo)
                        .last("LIMIT 1")
        );
        int attemptNo = latest == null || latest.getAttemptNo() == null
                ? 1
                : latest.getAttemptNo() + 1;

        LocalDateTime now = LocalDateTime.now();
        Submission submission = new Submission();
        submission.setAssignmentId(assignmentId);
        submission.setStudentId(studentId);
        submission.setFileName(StringUtils.hasText(fileName) ? sanitizeFileName(fileName) : "main.py");
        submission.setSourceCode(sourceCode);
        submission.setAttemptNo(attemptNo);
        submission.setStatus(PENDING);
        submission.setSubmittedAt(now);
        submission.setDeleted(0);
        submission.setCreatedAt(now);
        submission.setUpdatedAt(now);
        submissionMapper.insert(submission);
        return new SubmissionCreateResult(submission.getId(), submission.getStatus());
    }

    @Transactional
    public SubmissionCreateResult createFromJson(Long studentId, SubmissionRequest request) {
        return createSubmission(
                studentId,
                request.assignmentId(),
                StringUtils.hasText(request.fileName()) ? request.fileName() : "main.py",
                request.sourceCode()
        );
    }

    public SubmissionVO getSubmission(Long userId, String roleCode, Long submissionId) {
        Submission submission = requireAccessibleSubmission(userId, roleCode, submissionId);
        Assignment assignment = assignmentMapper.selectById(submission.getAssignmentId());
        SysUser student = sysUserMapper.selectById(submission.getStudentId());
        return toVO(submission, assignment, student, true);
    }

    public SubmissionStatusVO getStatus(Long userId, String roleCode, Long submissionId) {
        Submission submission = requireAccessibleSubmission(userId, roleCode, submissionId);
        return new SubmissionStatusVO(
                submission.getId(),
                submission.getStatus(),
                progressMessage(submission),
                submission.getFunctionalScore(),
                formatDateTime(submission.getUpdatedAt())
        );
    }

    public List<RunResultVO> getResults(Long userId, String roleCode, Long submissionId) {
        Submission submission = requireAccessibleSubmission(userId, roleCode, submissionId);
        List<TestCase> testCases = testCaseMapper.selectList(
                Wrappers.<TestCase>lambdaQuery()
                        .eq(TestCase::getAssignmentId, submission.getAssignmentId())
                        .orderByAsc(TestCase::getSortOrder)
                        .orderByAsc(TestCase::getId)
        );
        if (testCases.isEmpty()) {
            return Collections.emptyList();
        }
        List<RunResult> runResults = runResultMapper.selectList(
                Wrappers.<RunResult>lambdaQuery()
                        .eq(RunResult::getSubmissionId, submissionId)
                        .orderByAsc(RunResult::getId)
        );
        Map<Long, RunResult> byTestCase = new HashMap<>();
        for (RunResult runResult : runResults) {
            byTestCase.put(runResult.getTestCaseId(), runResult);
        }

        boolean teacherView = TEACHER.equals(roleCode);
        return testCases.stream()
                .filter(item -> byTestCase.containsKey(item.getId()))
                .map(item -> toRunResultVO(item, byTestCase.get(item.getId()), teacherView))
                .toList();
    }

    public PageResult<SubmissionVO> pageSubmissions(Long userId, String roleCode, Long assignmentId,
                                                    Long studentId, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);

        var query = Wrappers.<Submission>lambdaQuery();
        if (STUDENT.equals(roleCode)) {
            query.eq(Submission::getStudentId, userId);
            if (assignmentId != null) {
                query.eq(Submission::getAssignmentId, assignmentId);
            }
        } else if (TEACHER.equals(roleCode)) {
            if (assignmentId != null) {
                requireOwnedAssignment(userId, assignmentId);
                query.eq(Submission::getAssignmentId, assignmentId);
            } else {
                List<Long> assignmentIds = ownedAssignmentIds(userId);
                if (assignmentIds.isEmpty()) {
                    return PageResult.of(Collections.emptyList(), 0, current, pageSize);
                }
                query.in(Submission::getAssignmentId, assignmentIds);
            }
            if (studentId != null) {
                query.eq(Submission::getStudentId, studentId);
            }
        } else {
            throw BusinessException.notFound("提交记录不存在");
        }

        query.select(Submission::getId,
                        Submission::getAssignmentId,
                        Submission::getStudentId,
                        Submission::getFileName,
                        Submission::getAttemptNo,
                        Submission::getStatus,
                        Submission::getFunctionalScore,
                        Submission::getAiScore,
                        Submission::getFinalScore,
                        Submission::getSubmittedAt,
                        Submission::getJudgedAt)
                .orderByDesc(Submission::getSubmittedAt)
                .orderByDesc(Submission::getId);

        Page<Submission> result = submissionMapper.selectPage(new Page<>(current, pageSize), query);
        List<Submission> submissions = result.getRecords();
        Map<Long, Assignment> assignments = loadAssignments(submissions);
        Map<Long, SysUser> students = loadStudents(submissions);
        List<SubmissionVO> records = submissions.stream()
                .map(item -> toVO(item, assignments.get(item.getAssignmentId()),
                        students.get(item.getStudentId()), false))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PageResult<SubmissionVO> pageMySubmissions(Long studentId, Long assignmentId, long page, long size) {
        return pageSubmissions(studentId, STUDENT, assignmentId, studentId, page, size);
    }

    @Transactional
    public void rejudge(Long teacherId, Long submissionId) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        requireOwnedAssignment(teacherId, submission.getAssignmentId());
        runResultMapper.delete(
                Wrappers.<RunResult>lambdaQuery().eq(RunResult::getSubmissionId, submissionId)
        );
        submissionMapper.update(null, Wrappers.<Submission>lambdaUpdate()
                .eq(Submission::getId, submissionId)
                .set(Submission::getStatus, PENDING)
                .set(Submission::getFunctionalScore, null)
                .set(Submission::getJudgedAt, null)
                .set(Submission::getUpdatedAt, LocalDateTime.now()));
    }

    private Assignment requireSubmittableAssignment(Long studentId, Long assignmentId) {
        if (assignmentId == null) {
            throw BusinessException.badRequest("作业 ID 不能为空");
        }
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null || student.getClazzId() == null) {
            throw BusinessException.notFound("学生信息或班级不存在");
        }
        Assignment assignment = assignmentMapper.selectById(assignmentId);
        if (assignment == null || !Objects.equals(assignment.getClazzId(), student.getClazzId())) {
            throw BusinessException.notFound("作业不存在");
        }
        if (!PUBLISHED.equals(assignment.getStatus())) {
            throw BusinessException.conflict("作业未发布，无法提交");
        }
        if (assignment.getDeadline() == null || !assignment.getDeadline().isAfter(LocalDateTime.now())) {
            throw BusinessException.conflict("作业已截止，无法提交");
        }
        return assignment;
    }

    private Submission requireAccessibleSubmission(Long userId, String roleCode, Long submissionId) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        if (STUDENT.equals(roleCode)) {
            if (!Objects.equals(submission.getStudentId(), userId)) {
                throw BusinessException.notFound("提交记录不存在");
            }
            return submission;
        }
        if (TEACHER.equals(roleCode)) {
            requireOwnedAssignment(userId, submission.getAssignmentId());
            return submission;
        }
        throw BusinessException.notFound("提交记录不存在");
    }

    private Assignment requireOwnedAssignment(Long teacherId, Long assignmentId) {
        Assignment assignment = assignmentMapper.selectById(assignmentId);
        if (assignment == null) {
            throw BusinessException.notFound("作业不存在");
        }
        Course course = courseMapper.selectById(assignment.getCourseId());
        if (course == null || !Objects.equals(course.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("作业不存在");
        }
        return assignment;
    }

    private List<Long> ownedAssignmentIds(Long teacherId) {
        List<Long> courseIds = courseMapper.selectList(
                        Wrappers.<Course>lambdaQuery().eq(Course::getTeacherId, teacherId)
                ).stream()
                .map(Course::getId)
                .toList();
        if (courseIds.isEmpty()) {
            return Collections.emptyList();
        }
        return assignmentMapper.selectList(
                        Wrappers.<Assignment>lambdaQuery().in(Assignment::getCourseId, courseIds)
                ).stream()
                .map(Assignment::getId)
                .toList();
    }

    private Map<Long, Assignment> loadAssignments(List<Submission> submissions) {
        Set<Long> ids = submissions.stream()
                .map(Submission::getAssignmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return assignmentMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Assignment::getId, item -> item));
    }

    private Map<Long, SysUser> loadStudents(List<Submission> submissions) {
        Set<Long> ids = submissions.stream()
                .map(Submission::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, item -> item));
    }

    private SubmissionVO toVO(Submission submission, Assignment assignment, SysUser student,
                              boolean includeSourceCode) {
        return new SubmissionVO(
                submission.getId(),
                submission.getAssignmentId(),
                assignment == null ? null : assignment.getTitle(),
                submission.getStudentId(),
                student == null ? null : student.getRealName(),
                student == null ? null : student.getStudentNo(),
                submission.getFileName(),
                includeSourceCode ? submission.getSourceCode() : null,
                submission.getAttemptNo(),
                submission.getStatus(),
                submission.getFunctionalScore(),
                submission.getAiScore(),
                submission.getFinalScore(),
                formatDateTime(submission.getSubmittedAt()),
                formatDateTime(submission.getJudgedAt())
        );
    }

    private RunResultVO toRunResultVO(TestCase testCase, RunResult runResult, boolean teacherView) {
        boolean hidden = testCase.getHidden() != null && testCase.getHidden() == 1;
        boolean mask = hidden && !teacherView;
        BigDecimal awardedScore = "PASSED".equals(runResult.getStatus())
                ? testCase.getScore()
                : BigDecimal.ZERO;
        return new RunResultVO(
                runResult.getId(),
                testCase.getId(),
                testCase.getName(),
                runResult.getStatus(),
                mask ? null : testCase.getInputData(),
                mask ? null : testCase.getExpectedOutput(),
                mask ? null : runResult.getActualOutput(),
                mask ? null : runResult.getErrorMessage(),
                mask ? null : runResult.getTimeMs(),
                mask ? null : runResult.getMemoryKb(),
                hidden,
                awardedScore
        );
    }

    private String progressMessage(Submission submission) {
        String status = submission.getStatus();
        if ("RUNNING".equals(status)) {
            long total = testCaseMapper.selectCount(
                    Wrappers.<TestCase>lambdaQuery()
                            .eq(TestCase::getAssignmentId, submission.getAssignmentId())
            );
            long completed = runResultMapper.selectCount(
                    Wrappers.<RunResult>lambdaQuery()
                            .eq(RunResult::getSubmissionId, submission.getId())
            );
            if (total <= 0) {
                return "正在判题";
            }
            return "正在执行第 " + Math.min(completed + 1, total) + "/" + total + " 个测试用例";
        }
        if (PENDING.equals(status)) {
            return "排队等待判题";
        }
        if ("SUCCESS".equals(status)) {
            return "判题完成";
        }
        if ("FAILED".equals(status)) {
            return "判题失败";
        }
        return status;
    }

    private String sanitizeFileName(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return "main.py";
        }
        String normalized = fileName.replace('\\', '/');
        int index = normalized.lastIndexOf('/');
        String name = index >= 0 ? normalized.substring(index + 1) : normalized;
        return StringUtils.hasText(name) ? name : "main.py";
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }
}