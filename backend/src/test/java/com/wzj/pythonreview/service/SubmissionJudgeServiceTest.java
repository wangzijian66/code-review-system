package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.TestCase;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.TestCaseMapper;
import com.wzj.pythonreview.runner.CodeRunResult;
import com.wzj.pythonreview.runner.CodeRunner;
import com.wzj.pythonreview.runner.CodeRunnerException;
import com.wzj.pythonreview.support.MybatisTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubmissionJudgeServiceTest {

    @BeforeAll
    static void initMybatisMetadata() {
        MybatisTestSupport.initEntityMetadata();
    }

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private TestCaseMapper testCaseMapper;

    @Mock
    private RubricItemMapper rubricItemMapper;

    @Mock
    private RunResultMapper runResultMapper;

    @Mock
    private CodeRunner codeRunner;

    private SubmissionJudgeService judgeService;

    @BeforeEach
    void setUp() {
        judgeService = new SubmissionJudgeService(
                submissionMapper,
                testCaseMapper,
                rubricItemMapper,
                runResultMapper,
                codeRunner,
                new FunctionalScoreCalculator()
        );
    }

    @Test
    void judgeRunsAllCasesAndCapsFunctionalScore() {
        when(submissionMapper.selectById(100L)).thenReturn(submission(100L, "PENDING"));
        when(testCaseMapper.selectList(any())).thenReturn(List.of(
                testCase(1L, "1 2\n", "3\n", "15"),
                testCase(2L, "2 2\n", "4\n", "15")
        ));
        when(codeRunner.run(anyString(), eq("1 2\n")))
                .thenReturn(new CodeRunResult(0, false, "3\n", "", 12));
        when(codeRunner.run(anyString(), eq("2 2\n")))
                .thenReturn(new CodeRunResult(0, false, "4\n", "", 10));
        when(rubricItemMapper.selectList(any()))
                .thenReturn(List.of(rubric(1L, "FUNCTION", "20"), rubric(2L, "AI", "25")));

        judgeService.judge(100L);

        verify(codeRunner, times(2)).run(anyString(), anyString());
        ArgumentCaptor<RunResult> runResultCaptor = ArgumentCaptor.forClass(RunResult.class);
        verify(runResultMapper, times(2)).insert(runResultCaptor.capture());
        assertThat(runResultCaptor.getAllValues())
                .extracting(RunResult::getStatus)
                .containsExactly("PASSED", "PASSED");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Wrapper<Submission>> updateCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(submissionMapper, times(2)).update(isNull(), updateCaptor.capture());

        Map<String, Object> finishedParams =
                ((LambdaUpdateWrapper<Submission>) updateCaptor.getAllValues().get(1))
                        .getParamNameValuePairs();
        assertThat(finishedParams.values()).contains("SUCCESS");
        assertThat(finishedParams.values()).anyMatch(value ->
                value instanceof BigDecimal number
                        && number.compareTo(new BigDecimal("20")) == 0);
    }

    @Test
    void judgeMarksSubmissionFailedWhenRunnerThrows() {
        when(submissionMapper.selectById(101L)).thenReturn(submission(101L, "PENDING"));
        when(testCaseMapper.selectList(any())).thenReturn(List.of(
                testCase(1L, "1 2\n", "3\n", "15")
        ));
        when(codeRunner.run(anyString(), anyString()))
                .thenThrow(new CodeRunnerException("Docker 不可用"));

        judgeService.judge(101L);

        verify(runResultMapper, never()).insert(any(RunResult.class));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Wrapper<Submission>> updateCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(submissionMapper, times(2)).update(isNull(), updateCaptor.capture());

        Map<String, Object> finishedParams =
                ((LambdaUpdateWrapper<Submission>) updateCaptor.getAllValues().get(1))
                        .getParamNameValuePairs();
        assertThat(finishedParams.values()).contains("FAILED");
        assertThat(finishedParams.values()).anyMatch(Objects::isNull);
    }

    @Test
    void judgeSkipsSubmissionThatIsAlreadyFinished() {
        when(submissionMapper.selectById(102L)).thenReturn(submission(102L, "SUCCESS"));

        judgeService.judge(102L);

        verify(submissionMapper, never()).update(any(), any());
        verify(codeRunner, never()).run(anyString(), anyString());
    }

    private Submission submission(Long id, String status) {
        Submission submission = new Submission();
        submission.setId(id);
        submission.setAssignmentId(1L);
        submission.setStatus(status);
        submission.setSourceCode("print(1)");
        return submission;
    }

    private TestCase testCase(Long id, String input, String expectedOutput, String score) {
        TestCase testCase = new TestCase();
        testCase.setId(id);
        testCase.setAssignmentId(1L);
        testCase.setInputData(input);
        testCase.setExpectedOutput(expectedOutput);
        testCase.setScore(new BigDecimal(score));
        return testCase;
    }

    private RubricItem rubric(Long id, String type, String score) {
        RubricItem item = new RubricItem();
        item.setId(id);
        item.setType(type);
        item.setScore(new BigDecimal(score));
        return item;
    }
}
