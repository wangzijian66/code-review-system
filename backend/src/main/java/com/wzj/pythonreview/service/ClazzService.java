package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.ClassSaveRequest;
import com.wzj.pythonreview.dto.ClassVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.StudentVO;
import com.wzj.pythonreview.entity.Clazz;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.CourseClass;
import com.wzj.pythonreview.entity.SysRole;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.CourseClassMapper;
import com.wzj.pythonreview.mapper.SysRoleMapper;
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
public class ClazzService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final String STUDENT_ROLE_CODE = "STUDENT";

    private final ClazzMapper clazzMapper;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final CourseClassMapper courseClassMapper;

    public PageResult<ClassVO> pageClasses(Long teacherId, long page, long size, String keyword) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String search = normalize(keyword);

        Page<Clazz> result = clazzMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<Clazz>lambdaQuery()
                        .eq(Clazz::getTeacherId, teacherId)
                        .and(StringUtils.hasText(search), wrapper -> wrapper
                                .like(Clazz::getCode, search)
                                .or()
                                .like(Clazz::getName, search))
                        .orderByDesc(Clazz::getCreatedAt)
                        .orderByDesc(Clazz::getId)
        );

        Map<Long, Long> studentCounts = loadStudentCounts(
                result.getRecords().stream().map(Clazz::getId).toList()
        );
        List<ClassVO> records = result.getRecords().stream()
                .map(clazz -> toClassVO(clazz, studentCounts.getOrDefault(clazz.getId(), 0L)))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public ClassVO createClass(Long teacherId, ClassSaveRequest request) {
        String code = normalize(request.code());
        assertClassCodeAvailable(code, null);

        LocalDateTime now = LocalDateTime.now();
        Clazz clazz = new Clazz();
        clazz.setCode(code);
        clazz.setName(normalize(request.name()));
        clazz.setGrade(normalizeNullable(request.grade()));
        clazz.setTeacherId(teacherId);
        clazz.setDeleted(0);
        clazz.setCreatedAt(now);
        clazz.setUpdatedAt(now);
        clazzMapper.insert(clazz);
        return toClassVO(clazzMapper.selectById(clazz.getId()), 0L);
    }

    public ClassVO updateClass(Long teacherId, Long classId, ClassSaveRequest request) {
        requireOwnedClass(teacherId, classId);
        String code = normalize(request.code());
        assertClassCodeAvailable(code, classId);

        clazzMapper.update(null, Wrappers.<Clazz>lambdaUpdate()
                .eq(Clazz::getId, classId)
                .set(Clazz::getCode, code)
                .set(Clazz::getName, normalize(request.name()))
                .set(Clazz::getGrade, normalizeNullable(request.grade()))
                .set(Clazz::getUpdatedAt, LocalDateTime.now()));

        Clazz clazz = requireOwnedClass(teacherId, classId);
        long studentCount = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getClazzId, classId)
        );
        return toClassVO(clazz, studentCount);
    }

    public void deleteClass(Long teacherId, Long classId) {
        requireOwnedClass(teacherId, classId);
        long studentCount = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getClazzId, classId)
        );
        if (studentCount > 0) {
            throw BusinessException.conflict("班级存在学生，请先移出学生");
        }
        long bindingCount = courseClassMapper.selectCount(
                Wrappers.<CourseClass>lambdaQuery().eq(CourseClass::getClazzId, classId)
        );
        if (bindingCount > 0) {
            throw BusinessException.conflict("班级已被课程绑定，请先解绑课程");
        }
        clazzMapper.deleteById(classId);
    }

    public PageResult<StudentVO> pageClassStudents(Long teacherId, Long classId,
                                                   long page, long size, String keyword) {
        Clazz clazz = requireOwnedClass(teacherId, classId);
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String search = normalize(keyword);
        Long studentRoleId = studentRoleId();

        Page<SysUser> result = sysUserMapper.selectPage(
                new Page<>(current, pageSize),
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getRoleId, studentRoleId)
                        .eq(SysUser::getClazzId, classId)
                        .and(StringUtils.hasText(search), wrapper -> wrapper
                                .like(SysUser::getUsername, search)
                                .or()
                                .like(SysUser::getRealName, search)
                                .or()
                                .like(SysUser::getStudentNo, search))
                        .orderByAsc(SysUser::getStudentNo)
                        .orderByAsc(SysUser::getId)
        );

        List<StudentVO> records = result.getRecords().stream()
                .map(user -> toStudentVO(user, clazz.getName()))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Transactional
    public void addStudents(Long teacherId, Long classId, List<Long> studentIds) {
        requireOwnedClass(teacherId, classId);
        Long studentRoleId = studentRoleId();
        Set<Long> ownedClassIds = loadOwnedClassIds(teacherId);

        for (Long studentId : new LinkedHashSet<>(studentIds)) {
            SysUser student = sysUserMapper.selectById(studentId);
            if (student == null || !Objects.equals(student.getRoleId(), studentRoleId)) {
                throw BusinessException.notFound("学生不存在");
            }
            if (Objects.equals(student.getClazzId(), classId)) {
                continue;
            }
            if (student.getClazzId() != null && !ownedClassIds.contains(student.getClazzId())) {
                throw BusinessException.conflict("学生已归属其他教师的班级，无法添加");
            }
            sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                    .eq(SysUser::getId, studentId)
                    .set(SysUser::getClazzId, classId)
                    .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        }
    }

    public void removeStudent(Long teacherId, Long classId, Long studentId) {
        requireOwnedClass(teacherId, classId);
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null || !Objects.equals(student.getClazzId(), classId)) {
            throw BusinessException.notFound("该学生不在当前班级");
        }
        sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, studentId)
                .set(SysUser::getClazzId, null)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
    }

    public PageResult<StudentVO> pageStudents(Long teacherId, long page, long size,
                                              String keyword, Long classId) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String search = normalize(keyword);
        Long studentRoleId = studentRoleId();

        Set<Long> ownedClassIds = loadOwnedClassIds(teacherId);
        if (classId != null) {
            requireOwnedClass(teacherId, classId);
        }

        var query = Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getRoleId, studentRoleId)
                .and(StringUtils.hasText(search), wrapper -> wrapper
                        .like(SysUser::getUsername, search)
                        .or()
                        .like(SysUser::getRealName, search)
                        .or()
                        .like(SysUser::getStudentNo, search));

        if (classId != null) {
            query.eq(SysUser::getClazzId, classId);
        } else {
            query.and(wrapper -> {
                wrapper.isNull(SysUser::getClazzId);
                if (!ownedClassIds.isEmpty()) {
                    wrapper.or().in(SysUser::getClazzId, ownedClassIds);
                }
            });
        }

        Page<SysUser> result = sysUserMapper.selectPage(
                new Page<>(current, pageSize),
                query.orderByAsc(SysUser::getStudentNo).orderByAsc(SysUser::getId)
        );

        Map<Long, String> classNames = loadClassNames(
                result.getRecords().stream().map(SysUser::getClazzId).filter(Objects::nonNull).toList()
        );
        List<StudentVO> records = result.getRecords().stream()
                .map(user -> toStudentVO(user, classNames.get(user.getClazzId())))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private Clazz requireOwnedClass(Long teacherId, Long classId) {
        Clazz clazz = clazzMapper.selectById(classId);
        if (clazz == null || !Objects.equals(clazz.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("班级不存在");
        }
        return clazz;
    }

    private void assertClassCodeAvailable(String code, Long excludeId) {
        Long count = clazzMapper.selectCount(
                Wrappers.<Clazz>lambdaQuery()
                        .eq(Clazz::getCode, code)
                        .ne(excludeId != null, Clazz::getId, excludeId)
        );
        if (count != null && count > 0) {
            throw BusinessException.conflict("班级编码已存在");
        }
    }

    private Long studentRoleId() {
        SysRole role = sysRoleMapper.selectOne(
                Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, STUDENT_ROLE_CODE)
        );
        if (role == null) {
            throw new IllegalStateException("学生角色数据不存在");
        }
        return role.getId();
    }

    private Set<Long> loadOwnedClassIds(Long teacherId) {
        return clazzMapper.selectList(
                        Wrappers.<Clazz>lambdaQuery().eq(Clazz::getTeacherId, teacherId)
                ).stream()
                .map(Clazz::getId)
                .collect(Collectors.toSet());
    }

    private Map<Long, Long> loadStudentCounts(List<Long> classIds) {
        if (classIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectList(
                        Wrappers.<SysUser>lambdaQuery().in(SysUser::getClazzId, classIds)
                ).stream()
                .filter(user -> user.getClazzId() != null)
                .collect(Collectors.groupingBy(SysUser::getClazzId, Collectors.counting()));
    }

    private Map<Long, String> loadClassNames(List<Long> classIds) {
        if (classIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return clazzMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(Clazz::getId, Clazz::getName));
    }

    private ClassVO toClassVO(Clazz clazz, long studentCount) {
        return new ClassVO(
                clazz.getId(),
                clazz.getCode(),
                clazz.getName(),
                clazz.getGrade(),
                studentCount,
                clazz.getCreatedAt() == null ? null : DATE_TIME_FORMATTER.format(clazz.getCreatedAt())
        );
    }

    private StudentVO toStudentVO(SysUser user, String clazzName) {
        return new StudentVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getStudentNo(),
                user.getClazzId(),
                clazzName,
                user.getStatus()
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
