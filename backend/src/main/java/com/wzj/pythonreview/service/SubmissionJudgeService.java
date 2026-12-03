package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionJudgeService {

    private static final int MAX_STORED_CHARS = 20000;
    private static final String PENDING = "PENDING";
    private static final String RUNNING = "RUNNING";
    private static final String SUCCESS = "SUCCESS";
    private static final String FAILED = "FAILED";
    private static final String PASSED = "PASSED";
    private static final String TIMEOUT = "TIMEOUT";
    private static final String ERROR = "ERROR";

    private final SubmissionMapper submissionMapper;
    private final TestCaseMapper testCaseMapper;
    private final RubricItemMapper rubricItemMapper;
    private final RunResultMapper runResultMapper;
    private final CodeRunner codeRunner;

    @Async("judgeExecutor")
    public void judgeAsync(Long submissionId) {
        judge(submissionId);
    }

    public void judge(Long submissionId) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            log.warn("Skip judging missing submission {}", submissionId);
            return;
        }
        if (!PENDING.equals(submission.getStatus()) && !RUNNING.equals(submission.getStatus())) {
            log.info("Skip judging submission {} with status {}", submissionId, submission.getStatus());
            return;
        }
        markRunning(submissionId);
        try {
            List<TestCase> testCases = testCaseMapper.selectList(
                    Wrappers.<TestCase>lambdaQuery()
                            .eq(TestCase::getAssignmentId, submission.getAssignmentId())
                            .orderByAsc(TestCase::getSortOrder)
                            .orderByAsc(TestCase::getId)
            );
            BigDecimal passedScore = BigDecimal.ZERO;
            for (TestCase testCase : testCases) {
                ExecuteOutcome outcome = executeCase(submission, testCase);
                if (PASSED.equals(outcome.status())) {
                    passedScore = passedScore.add(safeScore(testCase.getScore()));
                }
                runResultMapper.insert(outcome.runResult());
            }
            BigDecimal functionalScore = capFunctionalScore(submission.getAssignmentId(), passedScore);
            markFinished(submissionId, SUCCESS, functionalScore);
            log.info("Submission {} judged successfully with functional score {}",
                    submissionId, functionalScore);
        } catch (CodeRunnerException exception) {
            log.error("Judge infrastructure failed for submission {}", submissionId, exception);
            markFinished(submissionId, FAILED, null);
        } catch (Exception exception) {
            log.error("Judge task failed for submission {}", submissionId, exception);
            markFinished(submissionId, FAILED, null);
        }
    }

    private ExecuteOutcome executeCase(Submission submission, TestCase testCase) {
        long startedAt = System.nanoTime();
        CodeRunResult result;
        try {
            result = codeRunner.run(submission.getSourceCode(), testCase.getInputData());
        } catch (CodeRunnerException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CodeRunnerException("执行测试用例失败：" + exception.getMessage(), exception);
        }

        String status;
        String errorMessage = null;
        if (result.timedOut()) {
            status = TIMEOUT;
            errorMessage = "执行超时（5 秒）";
        } else if (result.exitCode() != 0) {
            status = ERROR;
            errorMessage = hasText(result.stderr())
                    ? result.stderr()
                    : "程序异常退出，退出码 " + result.exitCode();
        } else if (normalize(result.stdout()).equals(normalize(testCase.getExpectedOutput()))) {
            status = PASSED;
        } else {
            status = FAILED;
        }

        long durationMs = Math.max(
                result.durationMs(),
                (System.nanoTime() - startedAt) / 1_000_000L
        );
        RunResult runResult = new RunResult();
        runResult.setSubmissionId(submission.getId());
        runResult.setTestCaseId(testCase.getId());
        runResult.setStatus(status);
        runResult.setActualOutput(truncate(result.stdout()));
        runResult.setErrorMessage(truncate(errorMessage));
        runResult.setTimeMs((int) Math.min(durationMs, Integer.MAX_VALUE));
        runResult.setCreatedAt(LocalDateTime.now());
        return new ExecuteOutcome(status, runResult);
    }

    private BigDecimal capFunctionalScore(Long assignmentId, BigDecimal passedScore) {
        BigDecimal cap = rubricItemMapper.selectList(
                        Wrappers.<RubricItem>lambdaQuery()
                                .eq(RubricItem::getAssignmentId, assignmentId)
                                .eq(RubricItem::getType, "FUNCTION")
                ).stream()
                .map(item -> safeScore(item.getScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (cap.signum() <= 0) {
            return passedScore;
        }
        return passedScore.min(cap);
    }

    private void markRunning(Long submissionId) {
        LocalDateTime now = LocalDateTime.now();
        submissionMapper.update(null, Wrappers.<Submission>lambdaUpdate()
                .eq(Submission::getId, submissionId)
                .set(Submission::getStatus, RUNNING)
                .set(Submission::getUpdatedAt, now));
    }

    private void markFinished(Long submissionId, String status, BigDecimal functionalScore) {
        LocalDateTime now = LocalDateTime.now();
        submissionMapper.update(null, Wrappers.<Submission>lambdaUpdate()
                .eq(Submission::getId, submissionId)
                .set(Submission::getStatus, status)
                .set(Submission::getFunctionalScore, functionalScore)
                .set(Submission::getJudgedAt, now)
                .set(Submission::getUpdatedAt, now));
    }

    private BigDecimal safeScore(BigDecimal score) {
        return score == null ? BigDecimal.ZERO : score;
    }

    private String normalize(String output) {
        return output == null ? "" : output.strip();
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= MAX_STORED_CHARS ? value : value.substring(0, MAX_STORED_CHARS);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private record ExecuteOutcome(String status, RunResult runResult) {
    }
}