package com.wzj.pythonreview.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wzj.pythonreview.common.BusinessException;
import com.wzj.pythonreview.dto.AiReviewVO;
import com.wzj.pythonreview.dto.PageResult;
import com.wzj.pythonreview.dto.ReviewDetailVO;
import com.wzj.pythonreview.dto.ReviewHistoryVO;
import com.wzj.pythonreview.dto.ReviewQueueItemVO;
import com.wzj.pythonreview.dto.ReviewSubmitRequest;
import com.wzj.pythonreview.dto.ReviewSubmitResult;
import com.wzj.pythonreview.dto.RubricItemDTO;
import com.wzj.pythonreview.dto.RunResultVO;
import com.wzj.pythonreview.dto.SubmissionVO;
import com.wzj.pythonreview.entity.AiReview;
import com.wzj.pythonreview.entity.Assignment;
import com.wzj.pythonreview.entity.Grade;
import com.wzj.pythonreview.entity.ReviewRecord;
import com.wzj.pythonreview.entity.RubricItem;
import com.wzj.pythonreview.entity.RunResult;
import com.wzj.pythonreview.entity.Submission;
import com.wzj.pythonreview.entity.SysUser;
import com.wzj.pythonreview.mapper.AiReviewMapper;
import com.wzj.pythonreview.mapper.AssignmentMapper;
import com.wzj.pythonreview.mapper.GradeMapper;
import com.wzj.pythonreview.mapper.ReviewRecordMapper;
import com.wzj.pythonreview.mapper.RubricItemMapper;
import com.wzj.pythonreview.mapper.RunResultMapper;
import com.wzj.pythonreview.mapper.SubmissionMapper;
import com.wzj.pythonreview.mapper.SysUserMapper;
import com.wzj.pythonreview.service.AiReviewJsonParser.ParsedAiResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_PAGE_SIZE = 100L;
    private static final String TEACHER = "TEACHER";
    private static final String SUCCESS = "SUCCESS";
    private static final String FAILED = "FAILED";
    private static final String PENDING = "PENDING";
    private static final String RUNNING = "RUNNING";
    private static final String EXECUTION_ERROR = "EXECUTION_ERROR";
    private static final String RISK_HIGH = "RISK_HIGH";
    private static final String AI_CONFLICT = "AI_CONFLICT";
    private static final BigDecimal HIGH_RISK = new BigDecimal("0.6");
    private static final BigDecimal MEDIUM_RISK = new BigDecimal("0.3");

    private final SubmissionMapper submissionMapper;
    private final AssignmentMapper assignmentMapper;
    private final SysUserMapper sysUserMapper;
    private final RubricItemMapper rubricItemMapper;
    private final RunResultMapper runResultMapper;
    private final AiReviewMapper aiReviewMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final GradeMapper gradeMapper;
    private final SubmissionService submissionService;
    private final AiReviewService aiReviewService;
    private final AiReviewJsonParser jsonParser;
    private final AiReviewRiskCalculator riskCalculator;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PageResult<ReviewQueueItemVO> pageQueue(Long teacherId, Long assignmentId, String riskLevel,
                                                   long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String normalizedRisk = normalizeRiskLevel(riskLevel);

        List<Long> assignmentIds = resolveAssignmentIds(teacherId, assignmentId);
        if (assignmentIds.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }

        List<Submission> submissions = submissionMapper.selectList(
                Wrappers.<Submission>lambdaQuery()
                        .in(Submission::getAssignmentId, assignmentIds)
                        .in(Submission::getStatus, List.of(SUCCESS, FAILED))
                        .orderByDesc(Submission::getSubmittedAt)
                        .orderByDesc(Submission::getId)
        );
        if (submissions.isEmpty()) {
            return PageResult.of(Collections.emptyList(), 0, current, pageSize);
        }

        Map<Long, Assignment> assignments = loadAssignments(submissions);
        Map<Long, SysUser> students = loadStudents(submissions);
        List<Long> submissionIds = submissions.stream().map(Submission::getId).toList();
        Map<Long, AiReview> latestReviews = loadLatestReviews(submissionIds);
        Map<Long, List<RunResult>> runResults = loadRunResults(submissionIds);
        Set<Long> reviewedSubmissionIds = loadReviewedSubmissionIds(submissionIds);

        List<ReviewQueueItemVO> candidates = new ArrayList<>();
        for (Submission submission : submissions) {
            AiReview review = latestReviews.get(submission.getId());
            List<RunResult> results = runResults.getOrDefault(submission.getId(), Collections.emptyList());
            String triggerReason = detectTriggerReason(submission, results, review);
            if (reviewedSubmissionIds.contains(submission.getId())) {
                continue;
            }
            if (triggerReason == null) {
                continue;
            }
            BigDecimal riskScore = review == null ? null : review.getRiskScore();
            if (!matchesRiskLevel(triggerReason, riskScore, normalizedRisk)) {
                continue;
            }
            Assignment assignment = assignments.get(submission.getAssignmentId());
            SysUser student = students.get(submission.getStudentId());
            candidates.add(new ReviewQueueItemVO(
                    submission.getId(),
                    submission.getStudentId(),
                    student == null ? null : student.getRealName(),
                    student == null ? null : student.getStudentNo(),
                    submission.getAssignmentId(),
                    assignment == null ? null : assignment.getTitle(),
                    submission.getFunctionalScore(),
                    submission.getAiScore(),
                    riskScore,
                    triggerReason,
                    formatDateTime(submission.getSubmittedAt())
            ));
        }

        candidates.sort(Comparator
                .comparing(ReviewService::queueRisk, Comparator.reverseOrder())
                .thenComparing(ReviewQueueItemVO::submittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())));

        int from = (int) Math.min((current - 1) * pageSize, candidates.size());
        int to = (int) Math.min(from + pageSize, candidates.size());
        List<ReviewQueueItemVO> records = candidates.subList(from, to);
        return PageResult.of(records, candidates.size(), current, pageSize);
    }

    public ReviewDetailVO getDetail(Long teacherId, Long submissionId) {
        SubmissionVO submission = submissionService.getSubmission(teacherId, TEACHER, submissionId);
        Assignment assignment = assignmentMapper.selectById(submission.assignmentId());
        if (assignment == null) {
            throw BusinessException.notFound("作业不存在");
        }

        List<RunResultVO> runResults = submissionService.getResults(teacherId, TEACHER, submissionId);
        AiReviewVO aiReview = aiReviewService.getLatestReviewOrNull(submissionId);
        List<RubricItem> rubricItems = rubricItemMapper.selectList(
                Wrappers.<RubricItem>lambdaQuery()
                        .eq(RubricItem::getAssignmentId, assignment.getId())
                        .orderByAsc(RubricItem::getSortOrder)
                        .orderByAsc(RubricItem::getId)
        );
        List<RubricItemDTO> rubricDTOs = rubricItems.stream()
                .map(this::toRubricDTO)
                .toList();

        List<ReviewRecord> records = reviewRecordMapper.selectList(
                Wrappers.<ReviewRecord>lambdaQuery()
                        .eq(ReviewRecord::getSubmissionId, submissionId)
                        .orderByDesc(ReviewRecord::getCreatedAt)
                        .orderByDesc(ReviewRecord::getId)
        );
        Map<Long, String> teacherNames = loadTeacherNames(records);
        List<ReviewHistoryVO> history = records.stream()
                .map(record -> new ReviewHistoryVO(
                        record.getId(),
                        teacherNames.getOrDefault(record.getTeacherId(), "教师"),
                        record.getAiScoreSnapshot(),
                        record.getFinalScore(),
                        record.getComment(),
                        record.getDecision(),
                        parseScoreItems(record.getScoreDetailJson()),
                        formatDateTime(record.getCreatedAt())
                ))
                .toList();

        return new ReviewDetailVO(submission, runResults, aiReview, rubricDTOs, history);
    }

    @Transactional
    public ReviewSubmitResult submit(Long teacherId, Long submissionId, ReviewSubmitRequest request) {
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        Assignment assignment = submissionService.requireOwnedAssignment(teacherId, submission.getAssignmentId());
        if (PENDING.equals(submission.getStatus()) || RUNNING.equals(submission.getStatus())) {
            throw BusinessException.conflict("提交仍在判题中，暂不能复核");
        }

        List<RubricItem> rubrics = rubricItemMapper.selectList(
                Wrappers.<RubricItem>lambdaQuery()
                        .eq(RubricItem::getAssignmentId, assignment.getId())
                        .orderByAsc(RubricItem::getSortOrder)
                        .orderByAsc(RubricItem::getId)
        );
        if (rubrics.isEmpty()) {
            throw BusinessException.conflict("作业尚未配置评分点");
        }
        Map<Long, RubricItem> rubricById = rubrics.stream()
                .collect(Collectors.toMap(RubricItem::getId, item -> item));

        if (request.items() == null || request.items().isEmpty()) {
            throw BusinessException.badRequest("评分点分数不能为空");
        }
        Set<Long> seenRubricIds = new HashSet<>();
        List<Map<String, Object>> scoreItems = new ArrayList<>();
        BigDecimal computedFinalScore = BigDecimal.ZERO;
        for (ReviewSubmitRequest.ReviewScoreItem item : request.items()) {
            if (item == null || item.rubricItemId() == null) {
                throw BusinessException.badRequest("评分点 ID 不能为空");
            }
            RubricItem rubric = rubricById.get(item.rubricItemId());
            if (rubric == null) {
                throw BusinessException.badRequest("评分点不属于该作业");
            }
            if (!seenRubricIds.add(rubric.getId())) {
                throw BusinessException.badRequest("评分点不能重复");
            }
            if (item.score() == null) {
                throw BusinessException.badRequest("评分点分数不能为空");
            }
            if (item.score().compareTo(BigDecimal.ZERO) < 0) {
                throw BusinessException.badRequest("评分点分数不能小于 0");
            }
            if (rubric.getScore() != null && item.score().compareTo(rubric.getScore()) > 0) {
                throw BusinessException.badRequest("评分点【" + rubric.getName() + "】不能超过 "
                        + rubric.getScore().stripTrailingZeros().toPlainString() + " 分");
            }
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("rubricItemId", rubric.getId());
            detail.put("score", item.score());
            scoreItems.add(detail);
            computedFinalScore = computedFinalScore.add(item.score());
        }

        List<String> missingNames = rubrics.stream()
                .filter(rubric -> !seenRubricIds.contains(rubric.getId()))
                .map(RubricItem::getName)
                .toList();
        if (!missingNames.isEmpty()) {
            throw BusinessException.badRequest("缺少评分点：" + String.join("、", missingNames));
        }

        BigDecimal finalScore = computedFinalScore;
        if (request.finalScore() != null && request.finalScore().compareTo(finalScore) != 0) {
            throw BusinessException.badRequest("最终总分由评分点合计得出，请刷新后重试");
        }
        if (assignment.getTotalScore() != null && finalScore.compareTo(assignment.getTotalScore()) > 0) {
            throw BusinessException.badRequest("最终总分不能超过作业总分");
        }

        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        if (!"APPROVED".equals(decision) && !"MODIFIED".equals(decision)) {
            throw BusinessException.badRequest("复核决策只能是 APPROVED 或 MODIFIED");
        }

        LocalDateTime now = LocalDateTime.now();
        ReviewRecord record = new ReviewRecord();
        record.setSubmissionId(submissionId);
        record.setTeacherId(teacherId);
        record.setAiScoreSnapshot(submission.getAiScore());
        record.setScoreDetailJson(writeScoreDetail(scoreItems));
        record.setFinalScore(finalScore);
        record.setComment(StringUtils.hasText(request.comment()) ? request.comment().trim() : null);
        record.setDecision(decision);
        record.setCreatedAt(now);
        reviewRecordMapper.insert(record);

        Grade grade = gradeMapper.selectOne(
                Wrappers.<Grade>lambdaQuery()
                        .eq(Grade::getAssignmentId, assignment.getId())
                        .eq(Grade::getStudentId, submission.getStudentId())
                        .last("LIMIT 1")
        );
        boolean wasPublished = grade != null && grade.getPublished() != null && grade.getPublished() == 1;
        if (grade == null) {
            grade = new Grade();
            grade.setAssignmentId(assignment.getId());
            grade.setStudentId(submission.getStudentId());
            grade.setSubmissionId(submissionId);
            grade.setScore(finalScore);
            grade.setPublished(0);
            grade.setPublishedAt(null);
            grade.setCreatedAt(now);
            grade.setUpdatedAt(now);
            gradeMapper.insert(grade);
        } else {
            grade.setSubmissionId(submissionId);
            grade.setScore(finalScore);
            grade.setUpdatedAt(now);
            if (wasPublished) {
                grade.setPublished(1);
                grade.setPublishedAt(now);
            } else {
                grade.setPublished(0);
                grade.setPublishedAt(null);
            }
            gradeMapper.updateById(grade);
        }

        submissionMapper.update(null, Wrappers.<Submission>lambdaUpdate()
                .eq(Submission::getId, submissionId)
                .set(Submission::getFinalScore, finalScore)
                .set(Submission::getUpdatedAt, now));

        return new ReviewSubmitResult(grade.getId(), finalScore);
    }

    private List<Long> resolveAssignmentIds(Long teacherId, Long assignmentId) {
        if (assignmentId == null) {
            return submissionService.ownedAssignmentIds(teacherId);
        }
        submissionService.requireOwnedAssignment(teacherId, assignmentId);
        return List.of(assignmentId);
    }

    private Map<Long, Assignment> loadAssignments(List<Submission> submissions) {
        Set<Long> ids = submissions.stream()
                .map(Submission::getAssignmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return assignmentMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Assignment::getId, item -> item));
    }

    private Map<Long, SysUser> loadStudents(List<Submission> submissions) {
        Set<Long> ids = submissions.stream()
                .map(Submission::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, item -> item));
    }

    private Set<Long> loadReviewedSubmissionIds(List<Long> submissionIds) {
        if (submissionIds.isEmpty()) {
            return Collections.emptySet();
        }
        return reviewRecordMapper.selectList(
                        Wrappers.<ReviewRecord>lambdaQuery()
                                .select(ReviewRecord::getSubmissionId)
                                .in(ReviewRecord::getSubmissionId, submissionIds)
                ).stream()
                .map(ReviewRecord::getSubmissionId)
                .collect(Collectors.toSet());
    }

    private Map<Long, AiReview> loadLatestReviews(List<Long> submissionIds) {
        if (submissionIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<AiReview> reviews = aiReviewMapper.selectList(
                Wrappers.<AiReview>lambdaQuery()
                        .in(AiReview::getSubmissionId, submissionIds)
                        .orderByDesc(AiReview::getId)
        );
        Map<Long, AiReview> latest = new HashMap<>();
        for (AiReview review : reviews) {
            latest.putIfAbsent(review.getSubmissionId(), review);
        }
        return latest;
    }

    private Map<Long, List<RunResult>> loadRunResults(List<Long> submissionIds) {
        if (submissionIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return runResultMapper.selectList(
                        Wrappers.<RunResult>lambdaQuery()
                                .in(RunResult::getSubmissionId, submissionIds)
                                .orderByAsc(RunResult::getId)
                ).stream()
                .collect(Collectors.groupingBy(RunResult::getSubmissionId));
    }

    private String detectTriggerReason(Submission submission, List<RunResult> runResults, AiReview review) {
        if (riskCalculator.executionFailure(submission, runResults)) {
            return EXECUTION_ERROR;
        }
        if (review != null && review.getRiskScore() != null
                && review.getRiskScore().compareTo(HIGH_RISK) >= 0) {
            return RISK_HIGH;
        }
        if (review != null && SUCCESS.equals(review.getStatus())) {
            ParsedAiResult parsed = jsonParser.parseStored(review.getResultJson(), review.getConfidence());
            if (riskCalculator.conflict(parsed.dimensions(), runResults)) {
                return AI_CONFLICT;
            }
        }
        return null;
    }

    private boolean matchesRiskLevel(String triggerReason, BigDecimal riskScore, String riskLevel) {
        if (riskLevel == null) {
            return true;
        }
        boolean executionError = EXECUTION_ERROR.equals(triggerReason);
        if ("HIGH".equals(riskLevel)) {
            return executionError || (riskScore != null && riskScore.compareTo(HIGH_RISK) >= 0);
        }
        if ("MEDIUM".equals(riskLevel)) {
            return !executionError && riskScore != null
                    && riskScore.compareTo(MEDIUM_RISK) >= 0
                    && riskScore.compareTo(HIGH_RISK) < 0;
        }
        return !executionError && (riskScore == null || riskScore.compareTo(MEDIUM_RISK) < 0);
    }

    private String normalizeRiskLevel(String riskLevel) {
        if (!StringUtils.hasText(riskLevel)) {
            return null;
        }
        String normalized = riskLevel.trim().toUpperCase(Locale.ROOT);
        if (!"HIGH".equals(normalized) && !"MEDIUM".equals(normalized) && !"LOW".equals(normalized)) {
            throw BusinessException.badRequest("风险等级只能是 HIGH、MEDIUM 或 LOW");
        }
        return normalized;
    }

    private static BigDecimal queueRisk(ReviewQueueItemVO item) {
        if (EXECUTION_ERROR.equals(item.triggerReason())) {
            return BigDecimal.ONE;
        }
        return item.riskScore() == null ? BigDecimal.ZERO : item.riskScore();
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

    private Map<Long, String> loadTeacherNames(List<ReviewRecord> records) {
        Set<Long> ids = records.stream()
                .map(ReviewRecord::getTeacherId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        user -> user.getRealName() == null ? user.getUsername() : user.getRealName()));
    }

    private List<ReviewHistoryVO.ScoreItem> parseScoreItems(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode items = root == null ? null : root.get("items");
            if (items == null || !items.isArray()) {
                return List.of();
            }
            List<ReviewHistoryVO.ScoreItem> result = new ArrayList<>();
            for (JsonNode node : items) {
                if (node == null || !node.isObject()) {
                    continue;
                }
                JsonNode idNode = node.get("rubricItemId");
                JsonNode scoreNode = node.get("score");
                if (idNode == null || scoreNode == null || !idNode.isNumber() || !scoreNode.isNumber()) {
                    continue;
                }
                result.add(new ReviewHistoryVO.ScoreItem(idNode.asLong(), scoreNode.decimalValue()));
            }
            return result;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private String writeScoreDetail(List<Map<String, Object>> scoreItems) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("items", scoreItems);
        try {
            return objectMapper.writeValueAsString(root);
        } catch (Exception exception) {
            throw new IllegalStateException("评分详情序列化失败", exception);
        }
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }
}