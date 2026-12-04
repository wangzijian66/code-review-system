package com.wzj.pythonreview.service;

import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.RubricItemDTO;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.ClazzMapper;
import com.wzj.pythonreview.mapper.CourseClassMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import com.wzj.pythonreview.support.MybatisTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        MybatisTestSupport.initEntityMetadata();
    }

    @Mock
    private AssignmentMapper assignmentMapper;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private ClazzMapper clazzMapper;

    @Mock
    private CourseClassMapper courseClassMapper;

    @Mock
    private RubricItemMapper rubricItemMapper;

    @Mock
    private TestCaseMapper testCaseMapper;

    @Mock
    private SubmissionMapper submissionMapper;

    @InjectMocks
    private AssignmentService assignmentService;

    @Test
    void saveRubricsRejectsWhenSumDoesNotEqualTotalScore() {
        stubOwnedAssignment();

        List<RubricItemDTO> items = List.of(
                rubric("功能实现", "40", "0.4", 1),
                rubric("代码规范", "30", "0.3", 2),
                rubric("综合应用", "20", "0.3", 3)
        );

        BusinessException exception = catchThrowableOfType(
                () -> assignmentService.saveRubrics(9L, 1L, items),
                BusinessException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage())
                .contains("评分点分值合计 90 分")
                .contains("作业总分 100 分")
                .contains("相差 10 分");
        verify(rubricItemMapper, never()).insert(any(RubricItem.class));
    }

    @Test
    void saveRubricsSucceedsAndForcesWeightWhenSumMatchesTotalScore() {
        stubOwnedAssignment();

        List<RubricItemDTO> items = List.of(
                rubric("功能实现", "40", "0.4", 1),
                rubric("代码规范", "30", "0.3", 2),
                rubric("综合应用", "30", "0.3", 3)
        );

        assignmentService.saveRubrics(9L, 1L, items);

        ArgumentCaptor<RubricItem> captor = ArgumentCaptor.forClass(RubricItem.class);
        verify(rubricItemMapper, times(3)).insert(captor.capture());
        List<RubricItem> inserted = captor.getAllValues();
        assertThat(inserted).hasSize(3);
        assertThat(inserted).allSatisfy(item -> {
            assertThat(item.getAssignmentId()).isEqualTo(1L);
            assertThat(item.getWeight()).isEqualByComparingTo(new BigDecimal("1.0000"));
        });
        BigDecimal total = inserted.stream()
                .map(RubricItem::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(total).isEqualByComparingTo(new BigDecimal("100"));
    }

    private void stubOwnedAssignment() {
        Assignment assignment = new Assignment();
        assignment.setId(1L);
        assignment.setCourseId(2L);
        assignment.setTotalScore(new BigDecimal("100"));

        Course course = new Course();
        course.setId(2L);
        course.setTeacherId(9L);

        when(assignmentMapper.selectById(1L)).thenReturn(assignment);
        when(courseMapper.selectById(2L)).thenReturn(course);
    }

    private RubricItemDTO rubric(String name, String score, String weight, int sortOrder) {
        return new RubricItemDTO(
                null,
                name,
                null,
                "FUNCTION",
                new BigDecimal(score),
                new BigDecimal(weight),
                sortOrder
        );
    }
}
