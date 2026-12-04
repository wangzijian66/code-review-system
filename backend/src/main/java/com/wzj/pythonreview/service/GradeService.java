package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.GradeVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.ReviewRecord;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.GradeMapper;
import com.wzj.pythonreview.mapper.ReviewRecordMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GradeService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;

    private final GradeMapper gradeMapper;
    private final SubmissionMapper submissionMapper;
    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final SubmissionService submissionService;

    public PageResult<GradeVO> pageGrades(Long teacherId, Long assignmentId, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);

        List<Long> assignmentIds;
        if (assignmentId == null) {
            assignmentIds = submissionService.ownedAssignmentIds(teacherId);
        } else {
            submissionService.requireOwnedAssignment(teacherId, assignmentId);
            assignmentIds = List.of(assignmentId);
        }
        if (assignmentIds.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }

        Page<Grade> result = gradeMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Grade>lambdaQuery()
                        .in(Grade::getAssignmentId, assignmentIds)
                        .orderByDesc(Grade::getUpdatedAt)
                        .orderByDesc(Grade::getId)
        );
        return PageResult.of(toVOs(result.getRecords()), result.getTotal(), current, pageSize);
    }

    public PageResult<GradeVO> pageMyGrades(Long studentId, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        Page<Grade> result = gradeMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Grade>lambdaQuery()
                        .eq(Grade::getStudentId, studentId)
                        .eq(Grade::getPublished, 1)
                        .orderByDesc(Grade::getPublishedAt)
                        .orderByDesc(Grade::getId)
        );
        return PageResult.of(toVOs(result.getRecords()), result.getTotal(), current, pageSize);
    }

    @Transactional
    public void publish(Long teacherId, Long gradeId) {
        Grade grade = gradeMapper.selectById(gradeId);
        if (grade == null) {
            throw BusinessException.notFound("成绩不存在");
        }
        Assignment assignment = submissionService.requireOwnedAssignment(teacherId, grade.getAssignmentId());

        Long submissionId = grade.getSubmissionId();
        if (submissionId == null) {
            throw BusinessException.conflict("成绩尚未关联提交，不能发布");
        }
        Long reviewCount = reviewRecordMapper.selectCount(
                Wrappers.<ReviewRecord>lambdaQuery()
                        .eq(ReviewRecord::getSubmissionId, submissionId)
        );
        if (reviewCount == null || reviewCount == 0L) {
            throw BusinessException.conflict("该提交尚未完成教师复核，不能发布成绩");
        }
        if (assignment.getTotalScore() != null && grade.getScore() != null
                && grade.getScore().compareTo(assignment.getTotalScore()) > 0) {
            throw BusinessException.conflict("成绩超过作业总分，不能发布");
        }

        LocalDateTime now = LocalDateTime.now();
        grade.setPublished(1);
        grade.setPublishedAt(now);
        grade.setUpdatedAt(now);
        gradeMapper.updateById(grade);
    }

    private List<GradeVO> toVOs(List<Grade> grades) {
        if (grades.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> assignmentIds = grades.stream()
                .map(Grade::getAssignmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Assignment> assignments = assignmentIds.isEmpty()
                ? Collections.emptyMap()
                : assignmentMapper.selectBatchIds(assignmentIds).stream()
                        .collect(Collectors.toMap(Assignment::getId, item -> item));

        Set<Long> courseIds = assignments.values().stream()
                .map(Assignment::getCourseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Course> courses = courseIds.isEmpty()
                ? Collections.emptyMap()
                : courseMapper.selectBatchIds(courseIds).stream()
                        .collect(Collectors.toMap(Course::getId, item -> item));

        Set<Long> studentIds = grades.stream()
                .map(Grade::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, SysUser> students = studentIds.isEmpty()
                ? Collections.emptyMap()
                : sysUserMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, item -> item));

        Set<Long> submissionIds = grades.stream()
                .map(Grade::getSubmissionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Submission> submissions = submissionIds.isEmpty()
                ? Collections.emptyMap()
                : submissionMapper.selectBatchIds(submissionIds).stream()
                        .collect(Collectors.toMap(Submission::getId, item -> item));

        Map<Long, ReviewRecord> latestReviews = loadLatestReviews(submissionIds);

        return grades.stream()
                .map(grade -> {
                    Assignment assignment = assignments.get(grade.getAssignmentId());
                    Course course = assignment == null ? null : courses.get(assignment.getCourseId());
                    SysUser student = students.get(grade.getStudentId());
                    Submission submission = grade.getSubmissionId() == null
                            ? null : submissions.get(grade.getSubmissionId());
                    ReviewRecord review = grade.getSubmissionId() == null
                            ? null : latestReviews.get(grade.getSubmissionId());
                    return new GradeVO(
                            grade.getId(),
                            grade.getAssignmentId(),
                            assignment == null ? null : assignment.getTitle(),
                            grade.getStudentId(),
                            student == null ? null : student.getRealName(),
                            student == null ? null : student.getStudentNo(),
                            grade.getSubmissionId(),
                            course == null ? null : course.getName(),
                            submission == null ? null : submission.getFunctionalScore(),
                            submission == null ? null : submission.getAiScore(),
                            grade.getScore(),
                            review == null ? null : review.getComment(),
                            submission == null ? null : submission.getAttemptNo(),
                            grade.getPublished() != null && grade.getPublished() == 1,
                            formatDateTime(grade.getPublishedAt())
                    );
                })
                .toList();
    }

    private Map<Long, ReviewRecord> loadLatestReviews(Set<Long> submissionIds) {
        if (submissionIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ReviewRecord> records = reviewRecordMapper.selectList(
                Wrappers.<ReviewRecord>lambdaQuery()
                        .in(ReviewRecord::getSubmissionId, submissionIds)
                        .orderByDesc(ReviewRecord::getCreatedAt)
                        .orderByDesc(ReviewRecord::getId)
        );
        Map<Long, ReviewRecord> latest = new HashMap<>();
        for (ReviewRecord record : records) {
            latest.putIfAbsent(record.getSubmissionId(), record);
        }
        return latest;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }
}