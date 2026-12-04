package com.wzj.pythonreview.service;

import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.ReviewSubmitRequest;
import com.wzj.pythonreview.dto.ReviewSubmitResult;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.ReviewRecord;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.mapper.AiReviewMapper;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.GradeMapper;
import com.wzj.pythonreview.mapper.ReviewRecordMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        MybatisTestSupport.initEntityMetadata();
    }

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private AssignmentMapper assignmentMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private RubricItemMapper rubricItemMapper;

    @Mock
    private RunResultMapper runResultMapper;

    @Mock
    private AiReviewMapper aiReviewMapper;

    @Mock
    private ReviewRecordMapper reviewRecordMapper;

    @Mock
    private GradeMapper gradeMapper;

    @Mock
    private SubmissionService submissionService;

    @Mock
    private AiReviewService aiReviewService;

    @Mock
    private AiReviewJsonParser jsonParser;

    @Mock
    private AiReviewRiskCalculator riskCalculator;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    void submitRejectsWhenRubricItemIsMissing() {
        stubReviewContext();

        ReviewSubmitRequest request = new ReviewSubmitRequest(
                List.of(new ReviewSubmitRequest.ReviewScoreItem(11L, new BigDecimal("60"))),
                null,
                null,
                "APPROVED"
        );

        BusinessException exception = catchThrowableOfType(
                () -> reviewService.submit(9L, 7L, request),
                BusinessException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).isEqualTo("缺少评分点：代码规范");
        verify(reviewRecordMapper, never()).insert(any(ReviewRecord.class));
    }

    @Test
    void submitRejectsForgedFinalScore() {
        stubReviewContext();

        ReviewSubmitRequest request = new ReviewSubmitRequest(
                List.of(
                        new ReviewSubmitRequest.ReviewScoreItem(11L, new BigDecimal("60")),
                        new ReviewSubmitRequest.ReviewScoreItem(12L, new BigDecimal("40"))
                ),
                new BigDecimal("0"),
                null,
                "APPROVED"
        );

        BusinessException exception = catchThrowableOfType(
                () -> reviewService.submit(9L, 7L, request),
                BusinessException.class
        );

        assertThat(exception).isNotNull();
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).isEqualTo("最终总分由评分点合计得出，请刷新后重试");
        verify(reviewRecordMapper, never()).insert(any(ReviewRecord.class));
    }

    @Test
    void submitUsesComputedScoreWhenFinalScoreIsOmitted() {
        stubReviewContext();
        when(reviewRecordMapper.insert(any(ReviewRecord.class))).thenReturn(1);
        when(gradeMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            Grade grade = invocation.getArgument(0);
            grade.setId(99L);
            return 1;
        }).when(gradeMapper).insert(any(Grade.class));

        ReviewSubmitRequest request = new ReviewSubmitRequest(
                List.of(
                        new ReviewSubmitRequest.ReviewScoreItem(11L, new BigDecimal("60")),
                        new ReviewSubmitRequest.ReviewScoreItem(12L, new BigDecimal("40"))
                ),
                null,
                "复核通过",
                "APPROVED"
        );

        ReviewSubmitResult result = reviewService.submit(9L, 7L, request);

        assertThat(result.gradeId()).isEqualTo(99L);
        assertThat(result.finalScore()).isEqualByComparingTo(new BigDecimal("100"));
        ArgumentCaptor<ReviewRecord> captor = ArgumentCaptor.forClass(ReviewRecord.class);
        verify(reviewRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getFinalScore()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(captor.getValue().getScoreDetailJson())
                .contains("\"rubricItemId\":11")
                .contains("\"rubricItemId\":12");
        verify(submissionMapper).update(isNull(), any());
    }

    private void stubReviewContext() {
        Submission submission = new Submission();
        submission.setId(7L);
        submission.setAssignmentId(1L);
        submission.setStudentId(3L);
        submission.setStatus("SUCCESS");

        Assignment assignment = new Assignment();
        assignment.setId(1L);
        assignment.setTotalScore(new BigDecimal("100"));

        RubricItem function = new RubricItem();
        function.setId(11L);
        function.setAssignmentId(1L);
        function.setName("功能实现");
        function.setScore(new BigDecimal("60"));
        function.setSortOrder(1);

        RubricItem style = new RubricItem();
        style.setId(12L);
        style.setAssignmentId(1L);
        style.setName("代码规范");
        style.setScore(new BigDecimal("40"));
        style.setSortOrder(2);

        when(submissionMapper.selectById(7L)).thenReturn(submission);
        when(submissionService.requireOwnedAssignment(9L, 1L)).thenReturn(assignment);
        when(rubricItemMapper.selectList(any())).thenReturn(List.of(function, style));
    }
}
