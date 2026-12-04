package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.AssignmentDetailVO;
import com.wzj.pythonreview.dto.AssignmentSaveRequest;
import com.wzj.pythonreview.dto.AssignmentVO;
import com.wzj.pythonreview.dto.BatchPublishResult;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.RubricItemDTO;
import com.wzj.pythonreview.dto.TestCaseDTO;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.CourseClass;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.TestCase;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.CourseClassMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final String DRAFT = "DRAFT";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String CLOSED = "CLOSED";
    private static final Set<String> STATUSES = Set.of(DRAFT, PUBLISHED, CLOSED);
    private static final BigDecimal RUBRIC_SCORE_TOLERANCE = new BigDecimal("0.01");
    private static final BigDecimal RUBRIC_WEIGHT_FIXED = new BigDecimal("1.0000");

    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final ClazzMapper clazzMapper;
    private final CourseClassMapper courseClassMapper;
    private final RubricItemMapper rubricItemMapper;
    private final TestCaseMapper testCaseMapper;
    private final SubmissionMapper submissionMapper;

    public PageResult<AssignmentVO> pageAssignments(Long teacherId, long page, long size,
                                                    String keyword, Long courseId, String status) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String search = normalize(keyword);
        String statusFilter = normalize(status);

        if (StringUtils.hasText(statusFilter) && !STATUSES.contains(statusFilter)) {
            throw BusinessException.badRequest("作业状态不合法");
        }

        List<Long> ownedCourseIds = courseMapper.selectList(
                        Wrappers.<Course>lambdaQuery().eq(Course::getTeacherId, teacherId)
                ).stream()
                .map(Course::getId)
                .toList();
        if (ownedCourseIds.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }

        List<Long> courseFilter = ownedCourseIds;
        if (courseId != null) {
            if (!ownedCourseIds.contains(courseId)) {
                throw BusinessException.notFound("课程不存在");
            }
            courseFilter = List.of(courseId);
        }

        Page<Assignment> result = assignmentMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Assignment>lambdaQuery()
                        .in(Assignment::getCourseId, courseFilter)
                        .eq(StringUtils.hasText(statusFilter), Assignment::getStatus, statusFilter)
                        .like(StringUtils.hasText(search), Assignment::getTitle, search)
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

    public AssignmentDetailVO getAssignment(Long teacherId, Long assignmentId) {
        Assignment assignment = requireOwnedAssignment(teacherId, assignmentId);
        return toDetail(assignment);
    }

    @Transactional
    public AssignmentVO createAssignment(Long teacherId, AssignmentSaveRequest request) {
        validateTarget(teacherId, request.courseId(), request.clazzId());
        assertDeadlineFuture(request.deadline());

        LocalDateTime now = LocalDateTime.now();
        Assignment assignment = new Assignment();
        assignment.setCourseId(request.courseId());
        assignment.setClazzId(request.clazzId());
        assignment.setTitle(normalize(request.title()));
        assignment.setDescription(normalizeNullable(request.description()));
        assignment.setDeadline(request.deadline());
        assignment.setTotalScore(request.totalScore());
        assignment.setStatus(DRAFT);
        assignment.setDeleted(0);
        assignment.setCreatedAt(now);
        assignment.setUpdatedAt(now);
        assignmentMapper.insert(assignment);

        Assignment created = assignmentMapper.selectById(assignment.getId());
        return toVO(created,
                Map.of(created.getCourseId(), requireOwnedCourse(teacherId, created.getCourseId()).getName()),
                Map.of(created.getClazzId(), requireOwnedClass(teacherId, created.getClazzId()).getName()));
    }

    @Transactional
    public AssignmentVO updateAssignment(Long teacherId, Long assignmentId, AssignmentSaveRequest request) {
        Assignment existing = requireOwnedAssignment(teacherId, assignmentId);
        validateTarget(teacherId, request.courseId(), request.clazzId());
        assertDeadlineFuture(request.deadline());

        BigDecimal rubricSum = sumRubricScores(rubricItemMapper.selectList(
                Wrappers.<RubricItem>lambdaQuery().eq(RubricItem::getAssignmentId, assignmentId)
        ));
        BigDecimal testCaseSum = sumTestCaseScores(testCaseMapper.selectList(
                Wrappers.<TestCase>lambdaQuery().eq(TestCase::getAssignmentId, assignmentId)
        ));
        if (rubricSum.compareTo(request.totalScore()) > 0) {
            throw BusinessException.conflict("已有评分点分值合计超过新的作业总分");
        }
        if (testCaseSum.compareTo(request.totalScore()) > 0) {
            throw BusinessException.conflict("已有测试用例分值合计超过新的作业总分");
        }

        assignmentMapper.update(null, Wrappers.<Assignment>lambdaUpdate()
                .eq(Assignment::getId, existing.getId())
                .set(Assignment::getCourseId, request.courseId())
                .set(Assignment::getClazzId, request.clazzId())
                .set(Assignment::getTitle, normalize(request.title()))
                .set(Assignment::getDescription, normalizeNullable(request.description()))
                .set(Assignment::getDeadline, request.deadline())
                .set(Assignment::getTotalScore, request.totalScore())
                .set(Assignment::getUpdatedAt, LocalDateTime.now()));

        Assignment updated = requireOwnedAssignment(teacherId, assignmentId);
        Course course = requireOwnedCourse(teacherId, updated.getCourseId());
        Clazz clazz = requireOwnedClass(teacherId, updated.getClazzId());
        return toVO(updated, Map.of(course.getId(), course.getName()), Map.of(clazz.getId(), clazz.getName()));
    }

    @Transactional
    public void deleteAssignment(Long teacherId, Long assignmentId) {
        Assignment assignment = requireOwnedAssignment(teacherId, assignmentId);
        if (!DRAFT.equals(assignment.getStatus())) {
            throw BusinessException.conflict("仅草稿状态的作业可以删除");
        }
        rubricItemMapper.delete(Wrappers.<RubricItem>lambdaQuery()
                .eq(RubricItem::getAssignmentId, assignmentId));
        testCaseMapper.delete(Wrappers.<TestCase>lambdaQuery()
                .eq(TestCase::getAssignmentId, assignmentId));
        assignmentMapper.deleteById(assignmentId);
    }

    @Transactional
    public void publishAssignment(Long teacherId, Long assignmentId) {
        Assignment assignment = requireOwnedAssignment(teacherId, assignmentId);
        if (!DRAFT.equals(assignment.getStatus())) {
            throw BusinessException.conflict("仅草稿状态的作业可以发布");
        }

        List<RubricItem> rubrics = rubricItemMapper.selectList(
                Wrappers.<RubricItem>lambdaQuery()
                        .eq(RubricItem::getAssignmentId, assignmentId)
        );
        List<TestCase> testCases = testCaseMapper.selectList(
                Wrappers.<TestCase>lambdaQuery()
                        .eq(TestCase::getAssignmentId, assignmentId)
        );
        if (rubrics.isEmpty()) {
            throw BusinessException.conflict("发布前至少需要配置 1 个评分点");
        }
        if (testCases.isEmpty()) {
            throw BusinessException.conflict("发布前至少需要配置 1 条测试用例");
        }
        assertRubricTotalMatches(sumRubricScores(rubrics), assignment.getTotalScore(), "请调整评分点后再发布");
        if (sumTestCaseScores(testCases).compareTo(assignment.getTotalScore()) > 0) {
            throw BusinessException.conflict("测试用例分值合计不能超过作业总分");
        }

        assignmentMapper.update(null, Wrappers.<Assignment>lambdaUpdate()
                .eq(Assignment::getId, assignmentId)
                .set(Assignment::getStatus, PUBLISHED)
                .set(Assignment::getUpdatedAt, LocalDateTime.now()));
    }

    public BatchPublishResult batchPublish(Long teacherId, List<Long> ids) {
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(ids);
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (Long assignmentId : uniqueIds) {
            try {
                publishAssignment(teacherId, assignmentId);
                successCount++;
            } catch (BusinessException exception) {
                failCount++;
                errors.add("作业 " + assignmentId + "：" + exception.getMessage());
            }
        }
        return new BatchPublishResult(successCount, failCount, errors);
    }

    public List<RubricItemDTO> listRubrics(Long teacherId, Long assignmentId) {
        requireOwnedAssignment(teacherId, assignmentId);
        return rubricItemMapper.selectList(
                        Wrappers.<RubricItem>lambdaQuery()
                                .eq(RubricItem::getAssignmentId, assignmentId)
                                .orderByAsc(RubricItem::getSortOrder)
                                .orderByAsc(RubricItem::getId)
                ).stream()
                .map(this::toRubricDTO)
                .toList();
    }

    @Transactional
    public void saveRubrics(Long teacherId, Long assignmentId, List<RubricItemDTO> items) {
        Assignment assignment = requireOwnedAssignment(teacherId, assignmentId);
        BigDecimal sum = sumRubricScoresDto(items);
        assertRubricTotalMatches(sum, assignment.getTotalScore(), "请调整评分点后再保存");

        rubricItemMapper.delete(Wrappers.<RubricItem>lambdaQuery()
                .eq(RubricItem::getAssignmentId, assignmentId));
        LocalDateTime now = LocalDateTime.now();
        for (RubricItemDTO item : items) {
            RubricItem entity = new RubricItem();
            entity.setAssignmentId(assignmentId);
            entity.setName(normalize(item.name()));
            entity.setDescription(normalizeNullable(item.description()));
            entity.setType(item.type());
            entity.setScore(item.score());
            entity.setWeight(RUBRIC_WEIGHT_FIXED);
            entity.setSortOrder(item.sortOrder());
            entity.setDeleted(0);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            rubricItemMapper.insert(entity);
        }
    }

    public List<TestCaseDTO> listTestCases(Long teacherId, Long assignmentId) {
        requireOwnedAssignment(teacherId, assignmentId);
        return testCaseMapper.selectList(
                        Wrappers.<TestCase>lambdaQuery()
                                .eq(TestCase::getAssignmentId, assignmentId)
                                .orderByAsc(TestCase::getSortOrder)
                                .orderByAsc(TestCase::getId)
                ).stream()
                .map(this::toTestCaseDTO)
                .toList();
    }

    @Transactional
    public void saveTestCases(Long teacherId, Long assignmentId, List<TestCaseDTO> items) {
        Assignment assignment = requireOwnedAssignment(teacherId, assignmentId);
        if (items == null || items.isEmpty()) {
            throw BusinessException.badRequest("至少需要 1 条测试用例");
        }
        BigDecimal sum = sumTestCaseScoresDto(items);
        if (sum.compareTo(assignment.getTotalScore()) > 0) {
            throw BusinessException.conflict("测试用例分值合计不能超过作业总分");
        }

        testCaseMapper.delete(Wrappers.<TestCase>lambdaQuery()
                .eq(TestCase::getAssignmentId, assignmentId));
        LocalDateTime now = LocalDateTime.now();
        for (TestCaseDTO item : items) {
            TestCase entity = new TestCase();
            entity.setAssignmentId(assignmentId);
            entity.setName(normalize(item.name()));
            entity.setInputData(item.inputData());
            entity.setExpectedOutput(item.expectedOutput());
            entity.setScore(item.score());
            entity.setHidden(Boolean.TRUE.equals(item.hidden()) ? 1 : 0);
            entity.setSortOrder(item.sortOrder());
            entity.setDeleted(0);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            testCaseMapper.insert(entity);
        }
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

    private void validateTarget(Long teacherId, Long courseId, Long clazzId) {
        requireOwnedCourse(teacherId, courseId);
        requireOwnedClass(teacherId, clazzId);
        Long bindingCount = courseClassMapper.selectCount(
                Wrappers.<CourseClass>lambdaQuery()
                        .eq(CourseClass::getCourseId, courseId)
                        .eq(CourseClass::getClazzId, clazzId)
        );
        if (bindingCount == null || bindingCount == 0) {
            throw BusinessException.badRequest("目标班级未绑定到所选课程");
        }
    }

    private Course requireOwnedCourse(Long teacherId, Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || !Objects.equals(course.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("课程不存在");
        }
        return course;
    }

    private Clazz requireOwnedClass(Long teacherId, Long clazzId) {
        Clazz clazz = clazzMapper.selectById(clazzId);
        if (clazz == null || !Objects.equals(clazz.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("班级不存在");
        }
        return clazz;
    }

    private void assertDeadlineFuture(LocalDateTime deadline) {
        if (deadline == null || !deadline.isAfter(LocalDateTime.now())) {
            throw BusinessException.badRequest("截止时间必须晚于当前时间");
        }
    }

    private void assertRubricTotalMatches(BigDecimal rubricSum, BigDecimal totalScore, String action) {
        BigDecimal total = totalScore == null ? BigDecimal.ZERO : totalScore;
        BigDecimal diff = rubricSum.subtract(total).abs();
        if (diff.compareTo(RUBRIC_SCORE_TOLERANCE) > 0) {
            throw BusinessException.badRequest("评分点分值合计 " + plainScore(rubricSum)
                    + " 分，与作业总分 " + plainScore(total)
                    + " 分相差 " + plainScore(diff) + " 分，" + action);
        }
    }

    private String plainScore(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private BigDecimal sumRubricScores(List<RubricItem> items) {
        return items.stream()
                .map(RubricItem::getScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumRubricScoresDto(List<RubricItemDTO> items) {
        if (items == null) {
            return BigDecimal.ZERO;
        }
        return items.stream()
                .map(RubricItemDTO::score)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumTestCaseScores(List<TestCase> items) {
        return items.stream()
                .map(TestCase::getScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumTestCaseScoresDto(List<TestCaseDTO> items) {
        if (items == null) {
            return BigDecimal.ZERO;
        }
        return items.stream()
                .map(TestCaseDTO::score)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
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
                Wrappers.<com.wzj.pythonreview.entity.Submission>lambdaQuery()
                        .eq(com.wzj.pythonreview.entity.Submission::getAssignmentId, assignment.getId())
        );
        return new AssignmentVO(
                assignment.getId(),
                assignment.getCourseId(),
                courseNames.get(assignment.getCourseId()),
                assignment.getClazzId(),
                clazzNames.get(assignment.getClazzId()),
                assignment.getTitle(),
                assignment.getDescription(),
                formatDateTime(assignment.getDeadline()),
                assignment.getTotalScore(),
                assignment.getStatus(),
                submissionCount,
                formatDateTime(assignment.getCreatedAt())
        );
    }

    private AssignmentDetailVO toDetail(Assignment assignment) {
        Course course = courseMapper.selectById(assignment.getCourseId());
        Clazz clazz = clazzMapper.selectById(assignment.getClazzId());
        Long submissionCount = submissionMapper.selectCount(
                Wrappers.<com.wzj.pythonreview.entity.Submission>lambdaQuery()
                        .eq(com.wzj.pythonreview.entity.Submission::getAssignmentId, assignment.getId())
        );
        long rubricCount = rubricItemMapper.selectCount(
                Wrappers.<RubricItem>lambdaQuery().eq(RubricItem::getAssignmentId, assignment.getId())
        );
        long testCaseCount = testCaseMapper.selectCount(
                Wrappers.<TestCase>lambdaQuery().eq(TestCase::getAssignmentId, assignment.getId())
        );
        return new AssignmentDetailVO(
                assignment.getId(),
                assignment.getCourseId(),
                course == null ? null : course.getName(),
                assignment.getClazzId(),
                clazz == null ? null : clazz.getName(),
                assignment.getTitle(),
                assignment.getDescription(),
                formatDateTime(assignment.getDeadline()),
                assignment.getTotalScore(),
                assignment.getStatus(),
                submissionCount,
                rubricCount,
                testCaseCount,
                formatDateTime(assignment.getCreatedAt()),
                formatDateTime(assignment.getUpdatedAt())
        );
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

    private TestCaseDTO toTestCaseDTO(TestCase item) {
        return new TestCaseDTO(
                item.getId(),
                item.getName(),
                item.getInputData(),
                item.getExpectedOutput(),
                item.getScore(),
                item.getHidden() != null && item.getHidden() == 1,
                item.getSortOrder()
        );
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeNullable(String value) {
        String normalized = normalize(value);
        return StringUtils.hasText(normalized) ? normalized : null;
    }
}