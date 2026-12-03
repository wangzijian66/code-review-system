package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.ClassVO;
import com.wzj.pythonreview.dto.CourseSaveRequest;
import com.wzj.pythonreview.dto.CourseVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.CourseClass;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.CourseClassMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;

    private final CourseMapper courseMapper;
    private final ClazzMapper clazzMapper;
    private final CourseClassMapper courseClassMapper;
    private final AssignmentMapper assignmentMapper;
    private final SysUserMapper sysUserMapper;

    public PageResult<CourseVO> pageCourses(Long teacherId, long page, long size, String keyword) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String search = normalize(keyword);

        Page<Course> result = courseMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Course>lambdaQuery()
                        .eq(Course::getTeacherId, teacherId)
                        .and(StringUtils.hasText(search), wrapper -> wrapper
                                .like(Course::getCode, search)
                                .or()
                                .like(Course::getName, search))
                        .orderByDesc(Course::getCreatedAt)
                        .orderByDesc(Course::getId)
        );

        Set<Long> ownedClassIds = loadOwnedClassIds(teacherId);
        Map<Long, Long> classCounts = loadClassCounts(
                result.getRecords().stream().map(Course::getId).toList(),
                ownedClassIds
        );

        List<CourseVO> records = result.getRecords().stream()
                .map(course -> toVO(course, classCounts.getOrDefault(course.getId(), 0L)))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public CourseVO createCourse(Long teacherId, CourseSaveRequest request) {
        String code = normalize(request.code());
        assertCourseCodeAvailable(code, null);

        LocalDateTime now = LocalDateTime.now();
        Course course = new Course();
        course.setCode(code);
        course.setName(normalize(request.name()));
        course.setTeacherId(teacherId);
        course.setDescription(normalizeNullable(request.description()));
        course.setStatus(StringUtils.hasText(request.status()) ? request.status() : "ACTIVE");
        course.setDeleted(0);
        course.setCreatedAt(now);
        course.setUpdatedAt(now);
        courseMapper.insert(course);
        return toVO(courseMapper.selectById(course.getId()), 0L);
    }

    public CourseVO updateCourse(Long teacherId, Long courseId, CourseSaveRequest request) {
        requireOwnedCourse(teacherId, courseId);
        String code = normalize(request.code());
        assertCourseCodeAvailable(code, courseId);

        courseMapper.update(null, Wrappers.<Course>lambdaUpdate()
                .eq(Course::getId, courseId)
                .set(Course::getCode, code)
                .set(Course::getName, normalize(request.name()))
                .set(Course::getDescription, normalizeNullable(request.description()))
                .set(Course::getStatus, StringUtils.hasText(request.status()) ? request.status() : "ACTIVE")
                .set(Course::getUpdatedAt, LocalDateTime.now()));

        Course course = requireOwnedCourse(teacherId, courseId);
        long classCount = countOwnedBindings(courseId, loadOwnedClassIds(teacherId));
        return toVO(course, classCount);
    }

    public void deleteCourse(Long teacherId, Long courseId) {
        requireOwnedCourse(teacherId, courseId);
        long bindingCount = courseClassMapper.selectCount(
                Wrappers.<CourseClass>lambdaQuery().eq(CourseClass::getCourseId, courseId)
        );
        long assignmentCount = assignmentMapper.selectCount(
                Wrappers.<Assignment>lambdaQuery().eq(Assignment::getCourseId, courseId)
        );
        if (bindingCount > 0 || assignmentCount > 0) {
            throw BusinessException.conflict("课程已绑定班级或存在作业，无法删除");
        }
        courseMapper.deleteById(courseId);
    }

    public List<ClassVO> listBoundClasses(Long teacherId, Long courseId) {
        requireOwnedCourse(teacherId, courseId);
        List<Long> classIds = courseClassMapper.selectList(
                        Wrappers.<CourseClass>lambdaQuery().eq(CourseClass::getCourseId, courseId)
                ).stream()
                .map(CourseClass::getClazzId)
                .toList();
        if (classIds.isEmpty()) {
            return Collections.emptyList();
        }
        return clazzMapper.selectBatchIds(classIds).stream()
                .filter(clazz -> Objects.equals(clazz.getTeacherId(), teacherId))
                .sorted((left, right) -> Long.compare(left.getId(), right.getId()))
                .map(this::toClassVO)
                .toList();
    }

    @Transactional
    public void bindClasses(Long teacherId, Long courseId, List<Long> classIds) {
        requireOwnedCourse(teacherId, courseId);
        Set<Long> requestedIds = new LinkedHashSet<>(classIds);
        for (Long classId : requestedIds) {
            requireOwnedClass(teacherId, classId);
        }

        Set<Long> existingIds = courseClassMapper.selectList(
                        Wrappers.<CourseClass>lambdaQuery().eq(CourseClass::getCourseId, courseId)
                ).stream()
                .map(CourseClass::getClazzId)
                .collect(Collectors.toSet());

        for (Long classId : requestedIds) {
            if (existingIds.contains(classId)) {
                continue;
            }
            CourseClass binding = new CourseClass();
            binding.setCourseId(courseId);
            binding.setClazzId(classId);
            binding.setCreatedAt(LocalDateTime.now());
            courseClassMapper.insert(binding);
        }
    }

    public void unbindClass(Long teacherId, Long courseId, Long classId) {
        requireOwnedCourse(teacherId, courseId);
        CourseClass binding = courseClassMapper.selectOne(
                Wrappers.<CourseClass>lambdaQuery()
                        .eq(CourseClass::getCourseId, courseId)
                        .eq(CourseClass::getClazzId, classId)
        );
        if (binding == null) {
            throw BusinessException.notFound("该班级未绑定当前课程");
        }
        courseClassMapper.deleteById(binding.getId());
    }

    private Course requireOwnedCourse(Long teacherId, Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || !Objects.equals(course.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("课程不存在");
        }
        return course;
    }

    private Clazz requireOwnedClass(Long teacherId, Long classId) {
        Clazz clazz = clazzMapper.selectById(classId);
        if (clazz == null || !Objects.equals(clazz.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("班级不存在");
        }
        return clazz;
    }

    private void assertCourseCodeAvailable(String code, Long excludeId) {
        Long count = courseMapper.selectCount(
                Wrappers.<Course>lambdaQuery()
                        .eq(Course::getCode, code)
                        .ne(excludeId != null, Course::getId, excludeId)
        );
        if (count != null && count > 0) {
            throw BusinessException.conflict("课程编码已存在");
        }
    }

    private Set<Long> loadOwnedClassIds(Long teacherId) {
        return clazzMapper.selectList(
                        Wrappers.<Clazz>lambdaQuery().eq(Clazz::getTeacherId, teacherId)
                ).stream()
                .map(Clazz::getId)
                .collect(Collectors.toSet());
    }

    private Map<Long, Long> loadClassCounts(List<Long> courseIds, Set<Long> ownedClassIds) {
        if (courseIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = courseClassMapper.selectList(
                        Wrappers.<CourseClass>lambdaQuery().in(CourseClass::getCourseId, courseIds)
                ).stream()
                .filter(binding -> ownedClassIds.contains(binding.getClazzId()))
                .collect(Collectors.groupingBy(CourseClass::getCourseId, Collectors.counting()));
        return counts;
    }

    private long countOwnedBindings(Long courseId, Set<Long> ownedClassIds) {
        return courseClassMapper.selectList(
                        Wrappers.<CourseClass>lambdaQuery().eq(CourseClass::getCourseId, courseId)
                ).stream()
                .filter(binding -> ownedClassIds.contains(binding.getClazzId()))
                .count();
    }

    private CourseVO toVO(Course course, long classCount) {
        return new CourseVO(
                course.getId(),
                course.getCode(),
                course.getName(),
                course.getDescription(),
                course.getStatus(),
                classCount,
                course.getCreatedAt() == null ? null : DATE_TIME_FORMATTER.format(course.getCreatedAt())
        );
    }

    private ClassVO toClassVO(Clazz clazz) {
        long studentCount = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getClazzId, clazz.getId())
        );
        return new ClassVO(
                clazz.getId(),
                clazz.getCode(),
                clazz.getName(),
                clazz.getGrade(),
                studentCount,
                clazz.getCreatedAt() == null ? null : DATE_TIME_FORMATTER.format(clazz.getCreatedAt())
        );
    }

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeNullable(String value) {
        String normalized = normalize(value);
        return StringUtils.hasText(normalized) ? normalized : null;
    }
}


