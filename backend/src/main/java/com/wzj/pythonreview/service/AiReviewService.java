package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.config.DeepSeekProperties;
import com.wzj.pythonreview.dto.AiReviewVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.entity.AiReview;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Course;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.mapper.AiReviewMapper;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.CourseMapper;
import com.wzj.pythonreview.mapper.GradeMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedAiResult;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedDimension;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedProblem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AiReviewService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final String TEACHER = "TEACHER";
    private static final String STUDENT = "STUDENT";
    private static final String PENDING = "PENDING";
    private static final String RUNNING = "RUNNING";
    private static final String SUCCESS = "SUCCESS";
    private static final String FAILED = "FAILED";
    private static final String DEFAULT_MODEL = "deepseek-flash";
    private static final Set<String> ALLOWED_STATUSES = Set.of(PENDING, RUNNING, SUCCESS, FAILED);

    private final AiReviewMapper aiReviewMapper;
    private final SubmissionMapper submissionMapper;
    private final AssignmentMapper assignmentMapper;
    private final CourseMapper courseMapper;
    private final GradeMapper gradeMapper;
    private final AiReviewJsonParser jsonParser;
    private final DeepSeekProperties deepSeekProperties;

    @Transactional
    public TriggerOutcome trigger(Long teacherId, Long submissionId) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        requireOwnedSubmission(teacherId, submission);
        if (!SUCCESS.equals(submission.getStatus())) {
            throw BusinessException.conflict("提交尚未判题成功，无法进行 AI 评阅");
        }

        AiReview existing = latestReview(submissionId);
        if (existing != null && (PENDING.equals(existing.getStatus()) || RUNNING.equals(existing.getStatus()))) {
            return new TriggerOutcome(existing.getId(), existing.getStatus(), false);
        }

        LocalDateTime now = LocalDateTime.now();
        String model = resolveModel();
        if (existing == null) {
            AiReview review = new AiReview();
            review.setSubmissionId(submissionId);
            review.setModel(model);
            review.setPromptTokens(0);
            review.setCompletionTokens(0);
            review.setCost(BigDecimal.ZERO);
            review.setStatus(PENDING);
            review.setCreatedAt(now);
            review.setUpdatedAt(now);
            aiReviewMapper.insert(review);
            return new TriggerOutcome(review.getId(), PENDING, true);
        }

        aiReviewMapper.update(null, Wrappers.<AiReview>lambdaUpdate()
                .eq(AiReview::getId, existing.getId())
                .set(AiReview::getModel, model)
                .set(AiReview::getStatus, PENDING)
                .set(AiReview::getResultJson, null)
                .set(AiReview::getConfidence, null)
                .set(AiReview::getRiskScore, null)
                .set(AiReview::getErrorMessage, null)
                .set(AiReview::getPromptTokens, 0)
                .set(AiReview::getCompletionTokens, 0)
                .set(AiReview::getCost, BigDecimal.ZERO)
                .set(AiReview::getUpdatedAt, now));
        return new TriggerOutcome(existing.getId(), PENDING, true);
    }

    public AiReviewVO getReview(Long userId, String roleCode, Long submissionId) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        if (TEACHER.equals(roleCode)) {
            requireOwnedSubmission(userId, submission);
        } else if (STUDENT.equals(roleCode)) {
            requireStudentPublished(userId, submission);
        } else {
            throw BusinessException.notFound("提交记录不存在");
        }

        AiReview review = latestReview(submissionId);
        if (review == null) {
            throw BusinessException.notFound("AI 评阅结果不存在");
        }
        return toVO(review);
    }

    public AiReviewVO getLatestReviewOrNull(Long submissionId) {
        AiReview review = latestReview(submissionId);
        return review == null ? null : toVO(review);
    }
    public PageResult<AiReviewVO> pageReviews(Long teacherId, String status, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String normalizedStatus = StringUtils.hasText(status)
                ? status.trim().toUpperCase(Locale.ROOT)
                : null;
        if (normalizedStatus != null && !ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw BusinessException.badRequest("评阅状态只能是 PENDING、RUNNING、SUCCESS 或 FAILED");
        }

        List<Long> assignmentIds = ownedAssignmentIds(teacherId);
        if (assignmentIds.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }
        List<Long> submissionIds = submissionMapper.selectList(
                        Wrappers.<Submission>lambdaQuery()
                                .select(Submission::getId)
                                .in(Submission::getAssignmentId, assignmentIds)
                ).stream()
                .map(Submission::getId)
                .toList();
        if (submissionIds.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }

        var query = Wrappers.<AiReview>lambdaQuery()
                .in(AiReview::getSubmissionId, submissionIds)
                .orderByDesc(AiReview::getCreatedAt)
                .orderByDesc(AiReview::getId);
        if (normalizedStatus != null) {
            query.eq(AiReview::getStatus, normalizedStatus);
        }
        Page<AiReview> result = aiReviewMapper.selectPage(new Page<>(current, pageSize), query);
        List<AiReviewVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private AiReview latestReview(Long submissionId) {
        return aiReviewMapper.selectOne(
                Wrappers.<AiReview>lambdaQuery()
                        .eq(AiReview::getSubmissionId, submissionId)
                        .orderByDesc(AiReview::getId)
                        .last("LIMIT 1")
        );
    }

    private AiReviewVO toVO(AiReview review) {
        ParsedAiResult parsed = SUCCESS.equals(review.getStatus())
                ? jsonParser.parseStored(review.getResultJson(), review.getConfidence())
                : new ParsedAiResult(null, List.of(), List.of(), review.getConfidence());

        List<AiReviewVO.DimensionVO> dimensions = parsed.dimensions().stream()
                .map(this::toDimensionVO)
                .toList();
        List<AiReviewVO.ProblemVO> problems = parsed.problems().stream()
                .map(this::toProblemVO)
                .toList();
        return new AiReviewVO(
                review.getId(),
                review.getSubmissionId(),
                review.getModel(),
                review.getStatus(),
                parsed.summary(),
                dimensions,
                problems,
                review.getConfidence(),
                review.getRiskScore(),
                review.getPromptTokens() == null ? 0 : review.getPromptTokens(),
                review.getCompletionTokens() == null ? 0 : review.getCompletionTokens(),
                review.getCost() == null ? BigDecimal.ZERO : review.getCost(),
                formatDateTime(review.getCreatedAt())
        );
    }

    private AiReviewVO.DimensionVO toDimensionVO(ParsedDimension dimension) {
        return new AiReviewVO.DimensionVO(
                dimension.rubricItemId(),
                dimension.name(),
                dimension.score(),
                dimension.fullScore(),
                dimension.reason(),
                dimension.evidence()
        );
    }

    private AiReviewVO.ProblemVO toProblemVO(ParsedProblem problem) {
        return new AiReviewVO.ProblemVO(
                problem.line(),
                problem.severity(),
                problem.problem(),
                problem.suggestion()
        );
    }

    private void requireStudentPublished(Long studentId, Submission submission) {
        if (!Objects.equals(submission.getStudentId(), studentId)) {
            throw BusinessException.notFound("提交记录不存在");
        }
        long published = gradeMapper.selectCount(
                Wrappers.<Grade>lambdaQuery()
                        .eq(Grade::getSubmissionId, submission.getId())
                        .eq(Grade::getStudentId, studentId)
                        .eq(Grade::getPublished, 1)
        );
        if (published <= 0) {
            throw BusinessException.notFound("成绩尚未发布，AI 评阅暂不可见");
        }
    }

    private void requireOwnedSubmission(Long teacherId, Submission submission) {
        Assignment assignment = assignmentMapper.selectById(submission.getAssignmentId());
        if (assignment == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        Course course = courseMapper.selectById(assignment.getCourseId());
        if (course == null || !Objects.equals(course.getTeacherId(), teacherId)) {
            throw BusinessException.notFound("提交记录不存在");
        }
    }

    private List<Long> ownedAssignmentIds(Long teacherId) {
        List<Long> courseIds = courseMapper.selectList(
                        Wrappers.<Course>lambdaQuery()
                                .select(Course::getId)
                                .eq(Course::getTeacherId, teacherId)
                ).stream()
                .map(Course::getId)
                .toList();
        if (courseIds.isEmpty()) {
            return Collections.emptyList();
        }
        return assignmentMapper.selectList(
                        Wrappers.<Assignment>lambdaQuery()
                                .select(Assignment::getId)
                                .in(Assignment::getCourseId, courseIds)
                ).stream()
                .map(Assignment::getId)
                .toList();
    }

    private String resolveModel() {
        return StringUtils.hasText(deepSeekProperties.getModel())
                ? deepSeekProperties.getModel().trim()
                : DEFAULT_MODEL;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }

    public record TriggerOutcome(Long aiReviewId, String status, boolean dispatch) {
    }
}
