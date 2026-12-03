<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchSubmission, fetchSubmissionResults } from '@/api/submission'
import { fetchSubmissionAiReview, triggerAiReview } from '@/api/aiReview'

const route = useRoute()
const router = useRouter()

const POLL_INTERVAL_MS = 2000
const POLL_TIMEOUT_MS = 3 * 60 * 1000

const loading = ref(false)
const aiLoading = ref(false)
const triggering = ref(false)
const submission = ref(null)
const results = ref([])
const aiReview = ref(null)
const aiReviewLoaded = ref(false)
let pollTimer = null
let pollDeadline = 0

const submissionId = computed(() => Number(route.params.submissionId))
const canTrigger = computed(() => submission.value?.status === 'SUCCESS')
const isHighRisk = computed(
  () => aiReview.value?.riskScore !== null && aiReview.value?.riskScore !== undefined
    && Number(aiReview.value.riskScore) >= 0.6
)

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

function formatPercent(value) {
  if (value === null || value === undefined) return '-'
  return `${(Number(value) * 100).toFixed(0)}%`
}

function formatRisk(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(3)
}

function formatCost(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(6)
}

function stopPolling() {
  if (pollTimer) {
    window.clearTimeout(pollTimer)
    pollTimer = null
  }
}

async function loadPage() {
  loading.value = true
  stopPolling()
  try {
    const [submissionResponse, resultResponse] = await Promise.all([
      fetchSubmission(submissionId.value),
      fetchSubmissionResults(submissionId.value)
    ])
    submission.value = submissionResponse.data || null
    results.value = resultResponse.data || []
    await loadAiReview()
  } catch (error) {
    ElMessage.error(error.message || '加载提交详情失败')
  } finally {
    loading.value = false
  }
}

async function loadAiReview({ silentNotFound = true } = {}) {
  aiLoading.value = true
  try {
    const response = await fetchSubmissionAiReview(submissionId.value)
    aiReview.value = response.data || null
    aiReviewLoaded.value = true
    if (['PENDING', 'RUNNING'].includes(aiReview.value?.status)) {
      startPolling()
    }
  } catch (error) {
    const notFound = error.response?.status === 404 || error.code === 40400
    if (notFound && silentNotFound) {
      aiReview.value = null
      aiReviewLoaded.value = true
      return
    }
    ElMessage.error(error.message || '加载 AI 评阅失败')
  } finally {
    aiLoading.value = false
  }
}

function startPolling() {
  stopPolling()
  pollDeadline = Date.now() + POLL_TIMEOUT_MS
  const tick = async () => {
    try {
      const response = await fetchSubmissionAiReview(submissionId.value)
      aiReview.value = response.data || null
      if (['PENDING', 'RUNNING'].includes(aiReview.value?.status)) {
        if (Date.now() >= pollDeadline) {
          stopPolling()
          ElMessage.warning('AI 评阅耗时较长，请稍后刷新查看')
          return
        }
        pollTimer = window.setTimeout(tick, POLL_INTERVAL_MS)
        return
      }
      stopPolling()
      if (aiReview.value?.status === 'SUCCESS') {
        ElMessage.success('AI 评阅完成')
      } else if (aiReview.value?.status === 'FAILED') {
        ElMessage.warning('AI 评阅失败，请检查 DeepSeek 配置后重试')
      }
    } catch (error) {
      stopPolling()
      ElMessage.error(error.message || '查询 AI 评阅状态失败')
    }
  }
  pollTimer = window.setTimeout(tick, POLL_INTERVAL_MS)
}

async function handleTrigger() {
  if (!canTrigger.value) {
    ElMessage.warning('提交尚未判题成功，无法发起 AI 评阅')
    return
  }
  triggering.value = true
  try {
    const response = await triggerAiReview(submissionId.value)
    const data = response.data || {}
    aiReview.value = { ...(aiReview.value || {}), id: data.aiReviewId, status: data.status }
    aiReviewLoaded.value = true
    ElMessage.success(data.status === 'RUNNING' ? 'AI 评阅正在进行中' : 'AI 评阅任务已发起')
    startPolling()
  } catch (error) {
    ElMessage.error(error.message || '发起 AI 评阅失败')
  } finally {
    triggering.value = false
  }
}

function goBack() {
  router.push('/teacher/ai-reviews')
}

onMounted(loadPage)

onBeforeUnmount(stopPolling)
</script>

<template>
  <section v-loading="loading" class="review-detail-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 07 · AI REVIEW DETAIL</p>
        <h1>AI 评阅详情</h1>
        <p class="subtitle">
          <template v-if="submission">
            提交 #{{ submission.id }} · {{ submission.assignmentTitle || '未知作业' }} ·
            {{ submission.studentName || '未知学生' }} · 第 {{ submission.attemptNo || 1 }} 次提交
          </template>
        </p>
      </div>
      <el-button @click="goBack">返回列表</el-button>
    </div>

    <template v-if="submission">
      <el-card shadow="never" class="summary-card">
        <div class="summary-grid">
          <div class="summary-item">
            <span class="summary-label">判题状态</span>
            <el-tag :type="submissionStatusTypes[submission.status] || 'info'" effect="light">
              {{ submissionStatusLabels[submission.status] || submission.status }}
            </el-tag>
          </div>
          <div class="summary-item">
            <span class="summary-label">文件名</span>
            <strong>{{ submission.fileName || '-' }}</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">功能分</span>
            <strong>{{ formatScore(submission.functionalScore) }}</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">提交时间</span>
            <strong>{{ submission.submittedAt || '-' }}</strong>
          </div>
        </div>
      </el-card>

      <div class="review-grid">
        <el-card shadow="never" class="column-card">
          <template #header>
            <div class="card-header">
              <span>学生源码</span>
              <span class="card-hint">左侧源码</span>
            </div>
          </template>
          <pre class="source-code">{{ submission.sourceCode || '（源码为空）' }}</pre>
        </el-card>

        <el-card shadow="never" class="column-card">
          <template #header>
            <div class="card-header">
              <span>测试结果</span>
              <span class="card-hint">{{ results.length }} 个用例</span>
            </div>
          </template>
          <el-empty v-if="results.length === 0" description="暂无测试用例结果" />
          <div v-else class="result-list">
            <div v-for="(item, index) in results" :key="`${item.testCaseId}-${index}`" class="result-item">
              <div class="result-head">
                <div class="result-title">
                  <strong>{{ item.testCaseName || `测试用例 ${index + 1}` }}</strong>
                  <el-tag v-if="item.hidden" type="info" effect="plain" size="small">隐藏</el-tag>
                </div>
                <el-tag :type="resultStatusTypes[item.status] || 'info'" effect="light" size="small">
                  {{ resultStatusLabels[item.status] || item.status }}
                </el-tag>
              </div>
              <div class="case-grid">
                <div>
                  <span class="case-label">输入</span>
                  <pre>{{ item.inputData ?? '（空）' }}</pre>
                </div>
                <div>
                  <span class="case-label">期望输出</span>
                  <pre>{{ item.expectedOutput ?? '（空）' }}</pre>
                </div>
                <div>
                  <span class="case-label">实际输出</span>
                  <pre>{{ item.actualOutput ?? '（无输出）' }}</pre>
                </div>
                <div>
                  <span class="case-label">耗时</span>
                  <pre>{{ item.timeMs === null || item.timeMs === undefined ? '-' : `${item.timeMs} ms` }}</pre>
                </div>
              </div>
              <el-alert
                v-if="item.errorMessage"
                class="case-error"
                type="error"
                :closable="false"
                show-icon
                :title="item.errorMessage"
              />
            </div>
          </div>
        </el-card>

        <el-card v-loading="aiLoading" shadow="never" class="column-card ai-card">
          <template #header>
            <div class="card-header">
              <span>AI 评阅</span>
              <el-tag
                v-if="aiReview"
                :type="aiStatusTypes[aiReview.status] || 'info'"
                effect="light"
                size="small"
              >
                {{ aiStatusLabels[aiReview.status] || aiReview.status }}
              </el-tag>
              <el-tag v-else-if="aiReviewLoaded" type="info" effect="plain" size="small">暂无记录</el-tag>
            </div>
          </template>

          <div class="ai-toolbar">
            <el-button
              type="primary"
              :loading="triggering"
              :disabled="!canTrigger || ['PENDING', 'RUNNING'].includes(aiReview?.status)"
              @click="handleTrigger"
            >
              {{ aiReview ? '重新生成评阅' : '生成 AI 评阅' }}
            </el-button>
            <span class="ai-hint">仅判题成功的提交可评阅</span>
          </div>

          <el-alert
            v-if="!canTrigger"
            type="warning"
            :closable="false"
            show-icon
            title="提交尚未判题成功，无法进行 AI 评阅。"
          />

          <template v-else-if="!aiReview">
            <el-empty description="尚未生成 AI 评阅" />
          </template>

          <template v-else>
            <div class="ai-metrics">
              <div class="metric">
                <span class="summary-label">风险分</span>
                <div class="metric-value">
                  <strong>{{ formatRisk(aiReview.riskScore) }}</strong>
                  <el-tag v-if="isHighRisk" type="danger" effect="dark" size="small">高风险</el-tag>
                </div>
              </div>
              <div class="metric">
                <span class="summary-label">置信度</span>
                <strong>{{ formatPercent(aiReview.confidence) }}</strong>
              </div>
              <div class="metric">
                <span class="summary-label">Token</span>
                <strong>{{ aiReview.promptTokens ?? 0 }} / {{ aiReview.completionTokens ?? 0 }}</strong>
              </div>
              <div class="metric">
                <span class="summary-label">费用（元）</span>
                <strong>{{ formatCost(aiReview.cost) }}</strong>
              </div>
            </div>

            <el-alert
              v-if="['PENDING', 'RUNNING'].includes(aiReview.status)"
              type="info"
              :closable="false"
              show-icon
              :title="aiReview.status === 'PENDING' ? 'AI 评阅排队中，请稍候…' : 'DeepSeek 正在生成评阅…'"
            />
            <el-alert
              v-else-if="aiReview.status === 'FAILED'"
              type="error"
              :closable="false"
              show-icon
              title="AI 建议暂不可用，可检查 DeepSeek 配置后重新生成。"
            />

            <template v-else-if="aiReview.status === 'SUCCESS'">
              <div class="ai-section">
                <h3>整体评价</h3>
                <p class="summary-text">{{ aiReview.summary || '暂无总结' }}</p>
              </div>

              <div class="ai-section">
                <h3>分项评价</h3>
                <el-empty v-if="(aiReview.dimensions || []).length === 0" description="暂无分项评价" />
                <div v-else class="dimension-list">
                  <div
                    v-for="(item, index) in aiReview.dimensions"
                    :key="`${item.rubricItemId}-${index}`"
                    class="dimension-item"
                  >
                    <div class="dimension-head">
                      <strong>{{ item.name || '未命名评分点' }}</strong>
                      <span class="dimension-score">
                        {{ formatScore(item.score) }} / {{ formatScore(item.fullScore) }}
                      </span>
                    </div>
                    <p class="dimension-reason">{{ item.reason || '暂无评分理由' }}</p>
                    <p v-if="item.evidence" class="dimension-evidence">依据：{{ item.evidence }}</p>
                  </div>
                </div>
              </div>

              <div class="ai-section">
                <h3>问题与建议</h3>
                <el-empty v-if="(aiReview.problems || []).length === 0" description="未发现问题" />
                <div v-else class="problem-list">
                  <div
                    v-for="(item, index) in aiReview.problems"
                    :key="index"
                    class="problem-item"
                  >
                    <div class="problem-head">
                      <div class="problem-badges">
                        <el-tag
                          :type="severityTypes[item.severity] || 'info'"
                          effect="light"
                          size="small"
                        >
                          {{ severityLabels[item.severity] || item.severity || '提示' }}
                        </el-tag>
                        <span v-if="item.line" class="problem-line">第 {{ item.line }} 行</span>
                      </div>
                    </div>
                    <p class="problem-text">{{ item.problem || '未提供问题描述' }}</p>
                    <p class="problem-suggestion">建议：{{ item.suggestion || '请结合教师评语进一步改进' }}</p>
                  </div>
                </div>
              </div>
            </template>
          </template>
        </el-card>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="提交不存在或不可见">
      <el-button type="primary" @click="goBack">返回列表</el-button>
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

.summary-card {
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
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) minmax(0, 1.1fr);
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

.result-title,
.problem-badges {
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

.case-error {
  margin-top: 10px;
}

.ai-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.ai-hint {
  color: #94a3b8;
  font-size: 12px;
}

.ai-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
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
  margin-top: 16px;
}

.ai-section h3 {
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

@media (max-width: 1280px) {
  .review-grid {
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  }

  .ai-card {
    grid-column: 1 / -1;
  }
}

@media (max-width: 900px) {
  .page-heading,
  .ai-toolbar {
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
