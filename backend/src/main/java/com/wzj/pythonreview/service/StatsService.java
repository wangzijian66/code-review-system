package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.StudentStatsVO;
import com.wzj.pythonreview.dto.TeacherStatsVO;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.GradeMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 首页统计。所有口径均在 docs/03-api.md 12.3 中固定。
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final String PUBLISHED = "PUBLISHED";

    private final CourseMapper courseMapper;
    private final AssignmentMapper assignmentMapper;
    private final GradeMapper gradeMapper;
    private final SubmissionMapper submissionMapper;
    private final SysUserMapper sysUserMapper;
    private final SubmissionService submissionService;
    private final ReviewService reviewService;

    public TeacherStatsVO teacherStats(Long teacherId) {
        Long courseCount = courseMapper.selectCount(
                Wrappers.<Course>lambdaQuery().eq(Course::getTeacherId, teacherId)
        );
        List<Long> assignmentIds = submissionService.ownedAssignmentIds(teacherId);

        long activeAssignmentCount = 0L;
        if (!assignmentIds.isEmpty()) {
            Long count = assignmentMapper.selectCount(
                    Wrappers.<Assignment>lambdaQuery()
                            .in(Assignment::getId, assignmentIds)
                            .eq(Assignment::getStatus, PUBLISHED)
            );
            activeAssignmentCount = count == null ? 0L : count;
        }

        long pendingReviewCount = reviewService.pageQueue(teacherId, null, null, 1, 1).total();

        BigDecimal averageScore;
        if (assignmentIds.isEmpty()) {
            averageScore = zeroScore();
        } else {
            averageScore = averageScore(
                    Wrappers.<Grade>lambdaQuery()
                            .in(Grade::getAssignmentId, assignmentIds)
                            .eq(Grade::getPublished, 1)
            );
        }
        return new TeacherStatsVO(
                courseCount == null ? 0L : courseCount,
                activeAssignmentCount,
                pendingReviewCount,
                averageScore
        );
    }

    public StudentStatsVO studentStats(Long studentId) {
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null) {
            throw BusinessException.notFound("学生不存在");
        }

        List<Submission> submissions = submissionMapper.selectList(
                Wrappers.<Submission>lambdaQuery()
                        .select(Submission::getAssignmentId)
                        .eq(Submission::getStudentId, studentId)
        );
        Set<Long> submittedAssignmentIds = submissions.stream()
                .map(Submission::getAssignmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        long pendingAssignmentCount = 0L;
        if (student.getClazzId() != null) {
            var query = Wrappers.<Assignment>lambdaQuery()
                    .eq(Assignment::getClazzId, student.getClazzId())
                    .eq(Assignment::getStatus, PUBLISHED)
                    .gt(Assignment::getDeadline, LocalDateTime.now());
            if (!submittedAssignmentIds.isEmpty()) {
                query.notIn(Assignment::getId, submittedAssignmentIds);
            }
            Long count = assignmentMapper.selectCount(query);
            pendingAssignmentCount = count == null ? 0L : count;
        }

        BigDecimal averageScore = averageScore(
                Wrappers.<Grade>lambdaQuery()
                        .eq(Grade::getStudentId, studentId)
                        .eq(Grade::getPublished, 1)
        );
        return new StudentStatsVO(
                pendingAssignmentCount,
                (long) submittedAssignmentIds.size(),
                averageScore
        );
    }

    private BigDecimal averageScore(LambdaQueryWrapper<Grade> query) {
        List<Grade> grades = gradeMapper.selectList(query.select(Grade::getScore));
        if (grades.isEmpty()) {
            return zeroScore();
        }
        BigDecimal sum = BigDecimal.ZERO;
        long count = 0L;
        for (Grade grade : grades) {
            if (grade.getScore() != null) {
                sum = sum.add(grade.getScore());
                count++;
            }
        }
        if (count == 0L) {
            return zeroScore();
        }
        return sum.divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
    }

    private BigDecimal zeroScore() {
        return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
    }
}
