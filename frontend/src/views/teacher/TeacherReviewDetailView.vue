<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchReviewDetail, submitReview } from '@/api/review'
import { publishGrade } from '@/api/grade'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)
const publishing = ref(false)
const detail = ref(null)
const scoreForm = ref([])
const comment = ref('')
const decision = ref('APPROVED')
const finalScore = ref(0)

const submissionId = computed(() => Number(route.params.submissionId))
const submission = computed(() => detail.value?.submission || null)
const runResults = computed(() => detail.value?.runResults || [])
const aiReview = computed(() => detail.value?.aiReview || null)
const reviewHistory = computed(() => detail.value?.reviewHistory || [])

const submissionStatusLabels = {
  PENDING: '排队中',
  RUNNING: '判题中',
  SUCCESS: '判题成功',
  FAILED: '判题失败'
}

const submissionStatusTypes = {
  PENDING: 'info',
  RUNNING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger'
}

const resultStatusLabels = {
  PASSED: '通过',
  FAILED: '输出错误',
  TIMEOUT: '超时',
  ERROR: '运行异常'
}

const resultStatusTypes = {
  PASSED: 'success',
  FAILED: 'danger',
  TIMEOUT: 'warning',
  ERROR: 'danger'
}

const aiStatusLabels = {
  PENDING: '排队中',
  RUNNING: '评阅中',
  SUCCESS: '已完成',
  FAILED: '失败'
}

const aiStatusTypes = {
  PENDING: 'info',
  RUNNING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger'
}

const severityLabels = {
  BLOCKER: '阻断',
  MAJOR: '严重',
  MINOR: '一般',
  SUGGESTION: '建议'
}

const severityTypes = {
  BLOCKER: 'danger',
  MAJOR: 'danger',
  MINOR: 'warning',
  SUGGESTION: 'info'
}

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

function formatRisk(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(3)
}

function isHighRisk(value) {
  return value !== null && value !== undefined && Number(value) >= 0.6
}

function clampScore(value, maxScore) {
  const number = Number(value)
  const safe = Number.isFinite(number) ? number : 0
  const max = Number(maxScore)
  if (Number.isFinite(max) && safe > max) return max
  return safe < 0 ? 0 : safe
}

function pickDefaultScore(rubric, ai, historyItems) {
  const historyItem = historyItems.find(
    (item) => item.rubricItemId !== null && item.rubricItemId !== undefined
      && Number(item.rubricItemId) === Number(rubric.id)
  )
  if (historyItem) {
    return clampScore(historyItem.score, rubric.score)
  }
  const dimensions = ai?.dimensions || []
  const byId = dimensions.find(
    (item) => item.rubricItemId !== null && item.rubricItemId !== undefined
      && Number(item.rubricItemId) === Number(rubric.id)
  )
  if (byId) {
    return clampScore(byId.score, rubric.score)
  }
  const byName = dimensions.find(
    (item) => item.name && rubric.name && item.name.trim() === rubric.name.trim()
  )
  if (byName) {
    return clampScore(byName.score, rubric.score)
  }
  return 0
}

function buildScoreForm() {
  const latest = reviewHistory.value[0]
  const historyItems = latest?.items || []
  scoreForm.value = (detail.value?.rubricItems || []).map((rubric) => ({
    rubricItemId: rubric.id,
    name: rubric.name,
    type: rubric.type,
    description: rubric.description,
    maxScore: rubric.score,
    score: pickDefaultScore(rubric, aiReview.value, historyItems)
  }))
  comment.value = latest?.comment || ''
  decision.value = latest?.decision || 'APPROVED'
  syncTotal()
}

function syncTotal() {
  const total = scoreForm.value.reduce((sum, item) => sum + Number(item.score || 0), 0)
  finalScore.value = Number(total.toFixed(2))
}

async function loadDetail() {
  loading.value = true
  try {
    const response = await fetchReviewDetail(submissionId.value)
    detail.value = response.data || null
    buildScoreForm()
  } catch (error) {
    detail.value = null
    ElMessage.error(error.message || '加载复核详情失败')
  } finally {
    loading.value = false
  }
}

function buildPayload() {
  return {
    items: scoreForm.value.map((item) => ({
      rubricItemId: item.rubricItemId,
      score: Number(item.score)
    })),
    finalScore: Number(finalScore.value),
    comment: comment.value || null,
    decision: decision.value
  }
}

async function handleSave() {
  if (!scoreForm.value.length) {
    ElMessage.warning('该作业尚未配置评分点')
    return
  }
  try {
    await ElMessageBox.confirm('确认保存本次复核结果？保存后不会自动发布成绩。', '保存复核', {
      type: 'warning',
      confirmButtonText: '确认保存',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  saving.value = true
  try {
    await submitReview(submissionId.value, buildPayload())
    ElMessage.success('复核结果已保存')
    await loadDetail()
  } catch (error) {
    ElMessage.error(error.message || '保存复核失败')
  } finally {
    saving.value = false
  }
}

async function handleSaveAndPublish() {
  if (!scoreForm.value.length) {
    ElMessage.warning('该作业尚未配置评分点')
    return
  }
  try {
    await ElMessageBox.confirm('确认保存复核结果并立即发布成绩？发布后学生即可查看。', '保存并发布', {
      type: 'warning',
      confirmButtonText: '保存并发布',
      cancelButtonText: '取消'
    })
  } catch (error) {
    return
  }
  publishing.value = true
  try {
    const response = await submitReview(submissionId.value, buildPayload())
    const gradeId = response.data?.gradeId
    if (!gradeId) {
      throw new Error('复核结果缺少成绩 ID，发布失败')
    }
    await publishGrade(gradeId)
    ElMessage.success('复核已保存，成绩已发布')
    await loadDetail()
  } catch (error) {
    ElMessage.error(error.message || '保存并发布失败')
  } finally {
    publishing.value = false
  }
}

function goBack() {
  router.push('/teacher/reviews')
}

onMounted(loadDetail)
</script>

<template>
  <section class="review-detail-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 08 · REVIEW DETAIL</p>
        <h1>复核详情</h1>
        <p class="subtitle">查看源码、测试结果与 AI 评阅，调整各评分点分数后确认最终成绩。</p>
      </div>
      <div class="heading-actions">
        <el-button @click="goBack">返回队列</el-button>
        <el-button :loading="loading" @click="loadDetail">刷新</el-button>
      </div>
    </div>

    <template v-if="submission">
      <el-card shadow="never" class="summary-card">
        <div class="summary-grid">
          <div class="summary-item">
            <span class="summary-label">学生</span>
            <strong>{{ submission.studentName || '-' }}（{{ submission.studentNo || '-' }}）</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">作业</span>
            <strong>{{ submission.assignmentTitle || '-' }}</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">判题状态</span>
            <el-tag :type="submissionStatusTypes[submission.status] || 'info'" effect="light">
              {{ submissionStatusLabels[submission.status] || submission.status }}
            </el-tag>
          </div>
          <div class="summary-item">
            <span class="summary-label">功能分 / AI 分 / 风险分</span>
            <strong>
              {{ formatScore(submission.functionalScore) }} /
              {{ formatScore(submission.aiScore) }} /
              {{ formatRisk(aiReview?.riskScore) }}
            </strong>
          </div>
        </div>
      </el-card>

      <div class="review-grid">
        <el-card shadow="never" class="column-card">
          <template #header>
            <div class="card-header">
              <span>源码</span>
              <span class="card-hint">{{ submission.fileName || 'source.py' }}</span>
            </div>
          </template>
          <div class="source-code">
            <pre>{{ submission.sourceCode }}</pre>
          </div>
        </el-card>

        <el-card shadow="never" class="column-card">
          <template #header>
            <div class="card-header">
              <span>测试结果</span>
              <span class="card-hint">{{ runResults.length }} 个用例</span>
            </div>
          </template>
          <div class="result-list">
            <el-empty v-if="!runResults.length" description="暂无测试结果" :image-size="72" />
            <div v-for="item in runResults" :key="item.id" class="result-item">
              <div class="result-head">
                <div class="result-title">
                  <strong>{{ item.testCaseName || `用例 ${item.testCaseId}` }}</strong>
                  <el-tag v-if="item.hidden" type="info" effect="plain" size="small">隐藏用例</el-tag>
                </div>
                <el-tag :type="resultStatusTypes[item.status] || 'info'" effect="light">
                  {{ resultStatusLabels[item.status] || item.status }}
                </el-tag>
              </div>
              <div class="case-grid">
                <div>
                  <span class="case-label">输入</span>
                  <pre class="case-block">{{ item.inputData || '（无）' }}</pre>
                </div>
                <div>
                  <span class="case-label">期望输出</span>
                  <pre class="case-block">{{ item.expectedOutput || '（无）' }}</pre>
                </div>
              </div>
              <div v-if="item.actualOutput" class="case-error">
                <span class="case-label">实际输出</span>
                <pre class="case-block">{{ item.actualOutput }}</pre>
              </div>
              <p v-if="item.errorMessage" class="case-error-text">{{ item.errorMessage }}</p>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="column-card">
          <template #header>
            <div class="card-header">
              <span>AI 评阅与打分</span>
              <el-tag v-if="aiReview" :type="aiStatusTypes[aiReview.status] || 'info'" effect="light">
                {{ aiStatusLabels[aiReview.status] || aiReview.status }}
              </el-tag>
              <el-tag v-else type="info" effect="plain">暂无 AI 评阅</el-tag>
            </div>
          </template>

          <div v-if="aiReview" class="ai-block">
            <div class="ai-metrics">
              <div class="metric">
                <span class="summary-label">风险分</span>
                <div class="metric-value">
                  <strong>{{ formatRisk(aiReview.riskScore) }}</strong>
                  <el-tag v-if="isHighRisk(aiReview.riskScore)" type="danger" effect="dark" size="small">
                    高风险
                  </el-tag>
                </div>
              </div>
              <div class="metric">
                <span class="summary-label">置信度</span>
                <strong>{{ aiReview.confidence === null || aiReview.confidence === undefined ? '-' : `${(Number(aiReview.confidence) * 100).toFixed(0)}%` }}</strong>
              </div>
            </div>
            <p v-if="aiReview.summary" class="summary-text">{{ aiReview.summary }}</p>
            <div v-if="aiReview.dimensions?.length" class="ai-section">
              <h3>分项评价</h3>
              <div class="dimension-list">
                <div v-for="(item, index) in aiReview.dimensions" :key="index" class="dimension-item">
                  <div class="dimension-head">
                    <strong>{{ item.name || `维度 ${index + 1}` }}</strong>
                    <span class="dimension-score">{{ formatScore(item.score) }} / {{ formatScore(item.fullScore) }}</span>
                  </div>
                  <p v-if="item.reason" class="dimension-reason">{{ item.reason }}</p>
                  <p v-if="item.evidence" class="dimension-evidence">{{ item.evidence }}</p>
                </div>
              </div>
            </div>
            <div v-if="aiReview.problems?.length" class="ai-section">
              <h3>问题列表</h3>
              <div class="problem-list">
                <div v-for="(item, index) in aiReview.problems" :key="index" class="problem-item">
                  <div class="problem-head">
                    <el-tag :type="severityTypes[item.severity] || 'info'" effect="light" size="small">
                      {{ severityLabels[item.severity] || item.severity || '提示' }}
                    </el-tag>
                    <span v-if="item.line" class="problem-line">第 {{ item.line }} 行</span>
                  </div>
                  <p class="problem-text">{{ item.problem || '未提供问题描述' }}</p>
                  <p class="problem-suggestion">建议：{{ item.suggestion || '请结合测试结果进一步改进' }}</p>
                </div>
              </div>
            </div>
          </div>
          <el-empty v-else description="该提交暂无 AI 评阅结果，可直接人工复核" :image-size="72" />

          <el-divider />

          <div class="score-form">
            <h3>评分点打分</h3>
            <div v-for="item in scoreForm" :key="item.rubricItemId" class="score-row">
              <div class="score-label">
                <strong>{{ item.name }}</strong>
                <span v-if="item.description" class="score-desc">{{ item.description }}</span>
              </div>
              <div class="score-input">
                <el-input-number
                  v-model="item.score"
                  :min="0"
                  :max="Number(item.maxScore)"
                  :step="1"
                  :precision="2"
                  controls-position="right"
                  @change="syncTotal"
                />
                <span class="score-max">/ {{ formatScore(item.maxScore) }}</span>
              </div>
            </div>

            <div class="final-row">
              <span>最终总分</span>
              <el-input-number
                v-model="finalScore"
                :min="0"
                :step="1"
                :precision="2"
                controls-position="right"
              />
            </div>

            <div class="decision-row">
              <span>复核决策</span>
              <el-radio-group v-model="decision">
                <el-radio-button value="APPROVED">通过</el-radio-button>
                <el-radio-button value="MODIFIED">修改</el-radio-button>
              </el-radio-group>
            </div>

            <el-input
              v-model="comment"
              type="textarea"
              :rows="3"
              maxlength="2000"
              show-word-limit
              placeholder="填写教师评语（可选，最多 2000 字）"
            />

            <div class="form-actions">
              <el-button :loading="saving" :disabled="publishing" @click="handleSave">保存复核</el-button>
              <el-button type="primary" :loading="publishing" :disabled="saving" @click="handleSaveAndPublish">
                保存并发布成绩
              </el-button>
            </div>
          </div>
        </el-card>
      </div>

      <el-card shadow="never" class="history-card">
        <template #header>
          <div class="card-header">
            <span>复核历史</span>
            <span class="card-hint">共 {{ reviewHistory.length }} 条</span>
          </div>
        </template>
        <el-table :data="reviewHistory" border empty-text="暂无复核记录">
          <el-table-column prop="createdAt" label="复核时间" min-width="170" />
          <el-table-column prop="teacherName" label="教师" width="120" />
          <el-table-column label="AI 分快照" width="110" align="center">
            <template #default="{ row }">{{ formatScore(row.aiScoreSnapshot) }}</template>
          </el-table-column>
          <el-table-column label="最终分" width="100" align="center">
            <template #default="{ row }">{{ formatScore(row.finalScore) }}</template>
          </el-table-column>
          <el-table-column label="决策" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.decision === 'APPROVED' ? 'success' : 'warning'" effect="light">
                {{ row.decision === 'APPROVED' ? '通过' : '修改' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="comment" label="评语" min-width="240" show-overflow-tooltip />
        </el-table>
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="提交不存在或不可见">
      <el-button type="primary" @click="goBack">返回队列</el-button>
    </el-empty>
  </section>
</template>

<style scoped>
.eyebrow {
  margin: 0 0 10px;
  color: #2563eb;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.18em;
}

.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: clamp(28px, 4vw, 40px);
  letter-spacing: -0.03em;
}

.subtitle {
  margin: 10px 0 0;
  color: #64748b;
  font-size: 14px;
}

.heading-actions {
  display: flex;
  gap: 10px;
}

.summary-card,
.history-card {
  margin-bottom: 18px;
  border-color: #e2e8f0;
  border-radius: 16px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-item {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 8px;
}

.summary-label {
  color: #94a3b8;
  font-size: 12px;
}

.summary-item strong {
  overflow: hidden;
  color: #0f172a;
  font-size: 15px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.review-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) minmax(0, 1.2fr);
  gap: 16px;
  align-items: start;
}

.column-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #0f172a;
  font-weight: 700;
}

.card-hint {
  color: #94a3b8;
  font-size: 12px;
  font-weight: 400;
}

.source-code {
  max-height: 72vh;
  overflow: auto;
}

pre {
  margin: 0;
  padding: 12px 14px;
  overflow-x: auto;
  border-radius: 10px;
  background: #0f172a;
  color: #d1fae5;
  font-family: 'Cascadia Code', Consolas, monospace;
  font-size: 12px;
  line-height: 1.65;
  white-space: pre-wrap;
}

.result-list,
.dimension-list,
.problem-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 72vh;
  overflow: auto;
}

.result-item,
.dimension-item,
.problem-item {
  padding: 12px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.result-head,
.dimension-head,
.problem-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.result-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.case-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 10px;
}

.case-label {
  display: block;
  margin-bottom: 6px;
  color: #64748b;
  font-size: 12px;
}

.case-block {
  margin: 0;
  padding: 8px 10px;
  border-radius: 8px;
  background: #0f172a;
  color: #d1fae5;
  font-size: 11px;
  line-height: 1.5;
  white-space: pre-wrap;
  max-height: 120px;
  overflow: auto;
}

.case-error {
  margin-top: 10px;
}

.case-error-text {
  margin: 8px 0 0;
  color: #b91c1c;
  font-size: 12px;
}

.ai-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.metric {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 10px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #f8fafc;
}

.metric strong {
  color: #0f172a;
  font-size: 15px;
}

.metric-value {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-section {
  margin-top: 14px;
}

.ai-section h3,
.score-form h3 {
  margin: 0 0 10px;
  color: #0f172a;
  font-size: 14px;
}

.summary-text,
.dimension-reason,
.problem-text,
.problem-suggestion {
  margin: 0;
  color: #334155;
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
}

.dimension-score {
  color: #2563eb;
  font-weight: 700;
}

.dimension-evidence,
.problem-line {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 12px;
}

.problem-suggestion {
  margin-top: 6px;
  color: #0f766e;
}

.score-form {
  margin-top: 4px;
}

.score-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #e2e8f0;
}

.score-label {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}

.score-desc {
  color: #94a3b8;
  font-size: 12px;
}

.score-input {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 0 0 auto;
}

.score-input :deep(.el-input-number) {
  width: 120px;
}

.score-max {
  color: #94a3b8;
  font-size: 12px;
}

.final-row,
.decision-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 14px 0;
  color: #334155;
  font-size: 13px;
}

.final-row :deep(.el-input-number) {
  width: 140px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}

@media (max-width: 1280px) {
  .review-grid {
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  }

  .review-grid > :last-child {
    grid-column: 1 / -1;
  }
}

@media (max-width: 900px) {
  .page-heading,
  .heading-actions {
    align-items: flex-start;
    flex-direction: column;
  }

  .summary-grid,
  .review-grid,
  .case-grid,
  .ai-metrics {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>