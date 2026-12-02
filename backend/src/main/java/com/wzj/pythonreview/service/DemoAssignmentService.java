package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.dto.AssignmentVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DemoAssignmentService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;

    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final ClazzMapper clazzMapper;
    private final SubmissionMapper submissionMapper;

    public PageResult<AssignmentVO> pageAssignments(long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);

        Page<Assignment> result = assignmentMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Assignment>lambdaQuery()
                        .orderByDesc(Assignment::getCreatedAt)
                        .orderByDesc(Assignment::getId)
        );

        List<Assignment> assignments = result.getRecords();
        Map<Long, String> courseNames = loadCourseNames(assignments);
        Map<Long, String> clazzNames = loadClazzNames(assignments);

        List<AssignmentVO> records = assignments.stream()
                .map(assignment -> toVO(assignment, courseNames, clazzNames))
                .toList();

        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private Map<Long, String> loadCourseNames(List<Assignment> assignments) {
        Set<Long> ids = assignments.stream()
                .map(Assignment::getCourseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return courseMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Course::getId, Course::getName));
    }

    private Map<Long, String> loadClazzNames(List<Assignment> assignments) {
        Set<Long> ids = assignments.stream()
                .map(Assignment::getClazzId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return clazzMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Clazz::getId, Clazz::getName));
    }

    private AssignmentVO toVO(Assignment assignment,
                              Map<Long, String> courseNames,
                              Map<Long, String> clazzNames) {
        Long submissionCount = submissionMapper.selectCount(
                Wrappers.<Submission>lambdaQuery()
                        .eq(Submission::getAssignmentId, assignment.getId())
        );
        return new AssignmentVO(
                assignment.getId(),
                assignment.getCourseId(),
                courseNames.get(assignment.getCourseId()),
                assignment.getClazzId(),
                clazzNames.get(assignment.getClazzId()),
                assignment.getTitle(),
                assignment.getDescription(),
                assignment.getDeadline() == null ? null : DATE_TIME_FORMATTER.format(assignment.getDeadline()),
                assignment.getTotalScore(),
                assignment.getStatus(),
                submissionCount,
                assignment.getCreatedAt() == null ? null : DATE_TIME_FORMATTER.format(assignment.getCreatedAt())
        );
    }
}
