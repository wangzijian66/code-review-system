package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.RubricItemDTO;
import com.wzj.pythonreview.dto.SampleTestCaseVO;
import com.wzj.pythonreview.dto.StudentAssignmentDetailVO;
import com.wzj.pythonreview.dto.StudentAssignmentVO;
import com.wzj.pythonreview.dto.SubmissionBriefVO;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.entity.TestCase;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentAssignmentService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final String PUBLISHED = "PUBLISHED";
    private static final String CLOSED = "CLOSED";

    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;
    private final RubricItemMapper rubricItemMapper;
    private final TestCaseMapper testCaseMapper;
    private final SubmissionMapper submissionMapper;

    public PageResult<StudentAssignmentVO> pageAssignments(Long studentId, long page, long size,
                                                           String status) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        SysUser student = requireStudent(studentId);
        String statusFilter = normalize(status);

        if (StringUtils.hasText(statusFilter)
                && !PUBLISHED.equals(statusFilter)
                && !CLOSED.equals(statusFilter)
                && !"ALL".equalsIgnoreCase(statusFilter)) {
            throw BusinessException.badRequest("作业状态不合法");
        }

        LocalDateTime now = LocalDateTime.now();
        var query = Wrappers.<Assignment>lambdaQuery()
                .eq(Assignment::getClazzId, student.getClazzId())
                .in(Assignment::getStatus, PUBLISHED, CLOSED);
        if (CLOSED.equals(statusFilter)) {
            query.and(wrapper -> wrapper.eq(Assignment::getStatus, CLOSED)
                    .or()
                    .le(Assignment::getDeadline, now));
        } else if (PUBLISHED.equals(statusFilter)) {
            query.eq(Assignment::getStatus, PUBLISHED)
                    .gt(Assignment::getDeadline, now);
        }
        query.orderByAsc(Assignment::getDeadline).orderByDesc(Assignment::getId);

        Page<Assignment> result = assignmentMapper.selectPage(new Page<>(current, pageSize), query);
        List<Assignment> assignments = result.getRecords();
        Map<Long, String> courseNames = loadCourseNames(assignments);
        Map<Long, SubmissionStats> stats = loadSubmissionStats(
                studentId, assignments.stream().map(Assignment::getId).toList()
        );

        List<StudentAssignmentVO> records = assignments.stream()
                .map(assignment -> {
                    SubmissionStats item = stats.getOrDefault(assignment.getId(), SubmissionStats.EMPTY);
                    return new StudentAssignmentVO(
                            assignment.getId(),
                            courseNames.get(assignment.getCourseId()),
                            assignment.getTitle(),
                            formatDateTime(assignment.getDeadline()),
                            assignment.getTotalScore(),
                            effectiveStatus(assignment, now),
                            item.count(),
                            item.bestScore(),
                            PUBLISHED.equals(assignment.getStatus())
                                    && assignment.getDeadline() != null
                                    && assignment.getDeadline().isAfter(now),
                            remainingSeconds(assignment.getDeadline(), now)
                    );
                })
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public StudentAssignmentDetailVO getAssignment(Long studentId, Long assignmentId) {
        SysUser student = requireStudent(studentId);
        Assignment assignment = assignmentMapper.selectById(assignmentId);
        if (assignment == null
                || !Objects.equals(assignment.getClazzId(), student.getClazzId())
                || (!PUBLISHED.equals(assignment.getStatus()) && !CLOSED.equals(assignment.getStatus()))) {
            throw BusinessException.notFound("作业不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        Course course = courseMapper.selectById(assignment.getCourseId());
        List<RubricItem> rubrics = rubricItemMapper.selectList(
                Wrappers.<RubricItem>lambdaQuery()
                        .eq(RubricItem::getAssignmentId, assignmentId)
                        .orderByAsc(RubricItem::getSortOrder)
                        .orderByAsc(RubricItem::getId)
        );
        List<TestCase> sampleCases = testCaseMapper.selectList(
                Wrappers.<TestCase>lambdaQuery()
                        .eq(TestCase::getAssignmentId, assignmentId)
                        .eq(TestCase::getHidden, 0)
                        .orderByAsc(TestCase::getSortOrder)
                        .orderByAsc(TestCase::getId)
        );
        List<Submission> submissions = submissionMapper.selectList(
                Wrappers.<Submission>lambdaQuery()
                        .select(Submission::getId, Submission::getAssignmentId,
                                Submission::getAttemptNo, Submission::getStatus,
                                Submission::getFinalScore, Submission::getSubmittedAt)
                        .eq(Submission::getAssignmentId, assignmentId)
                        .eq(Submission::getStudentId, studentId)
                        .orderByDesc(Submission::getAttemptNo)
        );

        BigDecimal bestScore = submissions.stream()
                .map(Submission::getFinalScore)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(null);

        return new StudentAssignmentDetailVO(
                assignment.getId(),
                course == null ? null : course.getName(),
                assignment.getTitle(),
                formatDateTime(assignment.getDeadline()),
                assignment.getTotalScore(),
                effectiveStatus(assignment, now),
                submissions.size(),
                bestScore,
                PUBLISHED.equals(assignment.getStatus())
                        && assignment.getDeadline() != null
                        && assignment.getDeadline().isAfter(now),
                remainingSeconds(assignment.getDeadline(), now),
                assignment.getDescription(),
                rubrics.stream().map(this::toRubricDTO).toList(),
                sampleCases.stream().map(this::toSampleTestCase).toList(),
                submissions.stream()
                        .map(item -> new SubmissionBriefVO(
                                item.getId(),
                                item.getAttemptNo(),
                                item.getStatus(),
                                formatDateTime(item.getSubmittedAt())
                        ))
                        .toList()
        );
    }

    private SysUser requireStudent(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null || student.getClazzId() == null) {
            throw BusinessException.notFound("学生信息或班级不存在");
        }
        return student;
    }

    private Map<Long, String> loadCourseNames(List<Assignment> assignments) {
        Set<Long> ids = assignments.stream()
                .map(Assignment::getCourseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return courseMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Course::getId, Course::getName));
    }

    private Map<Long, SubmissionStats> loadSubmissionStats(Long studentId, List<Long> assignmentIds) {
        if (assignmentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Submission> submissions = submissionMapper.selectList(
                Wrappers.<Submission>lambdaQuery()
                        .select(Submission::getAssignmentId, Submission::getFinalScore)
                        .eq(Submission::getStudentId, studentId)
                        .in(Submission::getAssignmentId, assignmentIds)
        );
        return submissions.stream()
                .collect(Collectors.groupingBy(
                        Submission::getAssignmentId,
                        Collectors.collectingAndThen(Collectors.toList(), list -> {
                            BigDecimal best = list.stream()
                                    .map(Submission::getFinalScore)
                                    .filter(Objects::nonNull)
                                    .max(BigDecimal::compareTo)
                                    .orElse(null);
                            return new SubmissionStats(list.size(), best);
                        })
                ));
    }

    private RubricItemDTO toRubricDTO(RubricItem item) {
        return new RubricItemDTO(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getType(),
                item.getScore(),
                item.getWeight(),
                item.getSortOrder()
        );
    }

    private SampleTestCaseVO toSampleTestCase(TestCase item) {
        return new SampleTestCaseVO(
                item.getName(),
                item.getInputData(),
                item.getExpectedOutput(),
                item.getScore()
        );
    }

    private String effectiveStatus(Assignment assignment, LocalDateTime now) {
        if (CLOSED.equals(assignment.getStatus())
                || assignment.getDeadline() == null
                || !assignment.getDeadline().isAfter(now)) {
            return CLOSED;
        }
        return PUBLISHED;
    }

    private long remainingSeconds(LocalDateTime deadline, LocalDateTime now) {
        if (deadline == null) {
            return 0L;
        }
        long seconds = Duration.between(now, deadline).getSeconds();
        return Math.max(seconds, 0L);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }

    private record SubmissionStats(long count, BigDecimal bestScore) {
        private static final SubmissionStats EMPTY = new SubmissionStats(0L, null);
    }
}