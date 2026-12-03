<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchStudentAssignment } from '@/api/assignment'
import { fetchSubmissionAiReview } from '@/api/aiReview'
import {
  createSubmissionFile,
  createSubmissionJson,
  fetchSubmission,
  fetchSubmissionResults,
  fetchSubmissionStatus
} from '@/api/submission'

const route = useRoute()
const router = useRouter()

const MAX_SOURCE_BYTES = 1024 * 1024
const POLL_INTERVAL_MS = 2000
const POLL_TIMEOUT_MS = 2 * 60 * 1000

const loading = ref(false)
const detail = ref(null)
const now = ref(Date.now())
let timer = null

const sourceCode = ref('')
const selectedFile = ref(null)
const fileList = ref([])
const submitting = ref(false)

const activeSubmissionId = ref(null)
const activeSubmission = ref(null)
const activeStatus = ref(null)
const results = ref([])
const resultLoading = ref(false)
const aiReview = ref(null)
const aiReviewLoading = ref(false)
const polling = ref(false)
let pollTimer = null
let pollDeadline = 0

const rubrics = computed(() => detail.value?.rubrics || [])
const sampleTestCases = computed(() => detail.value?.sampleTestCases || [])
const submissions = computed(() => detail.value?.mySubmissions || [])
const canSubmit = computed(() => Boolean(detail.value?.canSubmit))
const hasActiveSubmission = computed(() => activeSubmissionId.value !== null)
const activeScore = computed(
  () => activeStatus.value?.functionalScore ?? activeSubmission.value?.functionalScore ?? null
)
const passedCount = computed(
  () => results.value.filter((item) => item.status === 'PASSED').length
)
const isAiHighRisk = computed(
  () => aiReview.value?.riskScore !== null
    && aiReview.value?.riskScore !== undefined
    && Number(aiReview.value.riskScore) >= 0.6
)
const activeAttemptNo = computed(
  () => activeSubmission.value?.attemptNo ?? findAttemptNo(activeSubmissionId.value)
)

const statusLabel = computed(() => (detail.value?.status === 'CLOSED' ? '已截止' : '进行中'))
const statusType = computed(() => (detail.value?.status === 'CLOSED' ? 'warning' : 'success'))

const typeLabels = {
  FUNCTION: '功能实现',
  AI: 'AI 评阅',
  MANUAL: '人工评分'
}

const submissionStatusLabels = {
  PENDING: '排队中',
  RUNNING: '判题中',
  SUCCESS: '成功',
  FAILED: '失败'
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

function parseDate(value) {
  if (!value) return null
  const date = new Date(value.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

function remainingText() {
  const deadline = parseDate(detail.value?.deadline)
  if (!deadline) return '-'
  const diff = deadline.getTime() - now.value
  if (diff <= 0) return '已截止'
  const totalSeconds = Math.floor(diff / 1000)
  const days = Math.floor(totalSeconds / 86400)
  const hours = Math.floor((totalSeconds % 86400) / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  if (days > 0) return `${days} 天 ${hours} 小时 ${minutes} 分`
  if (hours > 0) return `${hours} 小时 ${minutes} 分 ${seconds} 秒`
  return `${minutes} 分 ${seconds} 秒`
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

function typeLabel(value) {
  return typeLabels[value] || value || '-'
}

function findAttemptNo(submissionId) {
  return submissions.value.find((item) => Number(item.id) === Number(submissionId))?.attemptNo ?? null
}

function syncSubmissionQuery(submissionId) {
  router.replace({
    query: {
      ...route.query,
      submissionId: String(submissionId)
    }
  })
}

function stopPolling() {
  polling.value = false
  if (pollTimer) {
    window.clearTimeout(pollTimer)
    pollTimer = null
  }
}

async function loadDetail({ openQuery = false } = {}) {
  loading.value = true
  try {
    const response = await fetchStudentAssignment(route.params.id)
    detail.value = response.data || null
    if (openQuery && route.query.submissionId) {
      await openSubmission(route.query.submissionId, { syncQuery: false })
    }
  } catch (error) {
    detail.value = null
    ElMessage.error(error.message || '加载作业详情失败')
  } finally {
    loading.value = false
  }
}

async function handleFileChange(uploadFile) {
  const raw = uploadFile?.raw
  if (!raw) return
  const lowerName = raw.name.toLowerCase()
  if (!lowerName.endsWith('.py')) {
    ElMessage.error('仅支持 .py 文件')
    fileList.value = []
    selectedFile.value = null
    return
  }
  if (raw.size > MAX_SOURCE_BYTES) {
    ElMessage.error('源码不能超过 1 MB')
    fileList.value = []
    selectedFile.value = null
    return
  }
  try {
    sourceCode.value = await raw.text()
    selectedFile.value = raw
    ElMessage.success(`已读取 ${raw.name}`)
  } catch (error) {
    ElMessage.error('读取文件失败')
    fileList.value = []
    selectedFile.value = null
  }
}

function handleFileRemove() {
  selectedFile.value = null
}

function handleFileExceed() {
  ElMessage.warning('一次只能上传一个文件，请先移除已选文件')
}

async function submitCode() {
  if (!canSubmit.value) {
    ElMessage.warning('作业已截止，无法提交')
    return
  }
  if (!sourceCode.value.trim()) {
    ElMessage.warning('请先输入或上传 Python 源码')
    return
  }
  submitting.value = true
  try {
    const assignmentId = Number(route.params.id)
    const response = selectedFile.value
      ? await createSubmissionFile(assignmentId, selectedFile.value)
      : await createSubmissionJson({
          assignmentId,
          fileName: 'main.py',
          sourceCode: sourceCode.value
        })
    const data = response.data || {}
    ElMessage.success('提交成功，正在判题')
    await openSubmission(data.submissionId)
    await loadDetail()
  } catch (error) {
    ElMessage.error(error.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

async function openSubmission(submissionId, { syncQuery = true } = {}) {
  if (!submissionId) return
  stopPolling()
  activeSubmissionId.value = Number(submissionId)
  activeSubmission.value = null
  activeStatus.value = null
  results.value = []
  aiReview.value = null
  resultLoading.value = true
  if (syncQuery) {
    syncSubmissionQuery(submissionId)
  }
  try {
    const [submissionResponse, statusResponse] = await Promise.all([
      fetchSubmission(submissionId),
      fetchSubmissionStatus(submissionId)
    ])
    const submission = submissionResponse.data
    if (submission && Number(submission.assignmentId) !== Number(route.params.id)) {
      ElMessage.error('该提交记录不属于当前作业')
      clearActiveSubmission()
      return
    }
    activeSubmission.value = submission
    activeStatus.value = statusResponse.data
    if (['SUCCESS', 'FAILED'].includes(activeStatus.value?.status)) {
      await loadResults(submissionId)
      if (activeStatus.value?.status === 'SUCCESS') {
        await loadAiReview(submissionId)
      }
    } else {
      startPolling(submissionId)
    }
  } catch (error) {
    ElMessage.error(error.message || '加载提交结果失败')
  } finally {
    resultLoading.value = false
  }
}

async function loadResults(submissionId) {
  try {
    const response = await fetchSubmissionResults(submissionId)
    results.value = response.data || []
  } catch (error) {
    results.value = []
    ElMessage.error(error.message || '加载测试用例结果失败')
  }
}

async function loadAiReview(submissionId) {
  aiReviewLoading.value = true
  try {
    const response = await fetchSubmissionAiReview(submissionId)
    aiReview.value = response.data || null
  } catch (error) {
    aiReview.value = null
    if (error.response?.status !== 404 && error.code !== 40400) {
      ElMessage.error(error.message || '加载 AI 改进建议失败')
    }
  } finally {
    aiReviewLoading.value = false
  }
}

async function refreshActiveSubmission(submissionId) {
  try {
    const response = await fetchSubmission(submissionId)
    activeSubmission.value = response.data || null
  } catch (error) {
    // The status and case results are already available; detail refresh is best effort.
  }
}

function startPolling(submissionId) {
  stopPolling()
  polling.value = true
  pollDeadline = Date.now() + POLL_TIMEOUT_MS
  let failures = 0

  const tick = async () => {
    try {
      const response = await fetchSubmissionStatus(submissionId)
      activeStatus.value = response.data
      failures = 0
      const status = activeStatus.value?.status
      if (status === 'SUCCESS' || status === 'FAILED') {
        stopPolling()
        await Promise.all([loadResults(submissionId), refreshActiveSubmission(submissionId)])
        await loadDetail()
        if (status === 'SUCCESS') {
          await loadAiReview(submissionId)
          ElMessage.success('判题完成')
        } else {
          ElMessage.error('判题失败，请联系教师查看判题环境')
        }
        return
      }
      if (Date.now() >= pollDeadline) {
        stopPolling()
        ElMessage.warning('判题时间较长，请稍后在“我的提交”中查看结果')
        return
      }
      pollTimer = window.setTimeout(tick, POLL_INTERVAL_MS)
    } catch (error) {
      failures += 1
      if (failures >= 3) {
        stopPolling()
        ElMessage.error(error.message || '查询判题状态失败')
        return
      }
      pollTimer = window.setTimeout(tick, POLL_INTERVAL_MS)
    }
  }

  tick()
}

function clearActiveSubmission() {
  stopPolling()
  activeSubmissionId.value = null
  activeSubmission.value = null
  activeStatus.value = null
  results.value = []
  aiReview.value = null
  const query = { ...route.query }
  delete query.submissionId
  router.replace({ query })
}

function viewSubmission(row) {
  openSubmission(row.id)
}

function goBack() {
  router.push('/student/assignments')
}

onMounted(() => {
  loadDetail({ openQuery: true })
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
})

watch(
  () => route.params.id,
  () => {
    clearActiveSubmission()
    sourceCode.value = ''
    fileList.value = []
    selectedFile.value = null
    loadDetail({ openQuery: true })
  }
)

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer)
  }
  stopPolling()
})
</script>

<template>
  <section v-loading="loading" class="detail-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT · ASSIGNMENT DETAIL</p>
        <h1>{{ detail?.title || '作业详情' }}</h1>
        <p class="subtitle">
          <template v-if="detail">
            {{ detail.courseName || '未命名课程' }} ·
            截止 {{ detail.deadline || '-' }} ·
            总分 {{ formatScore(detail.totalScore) }}
          </template>
        </p>
      </div>
      <el-button @click="goBack">返回列表</el-button>
    </div>

    <template v-if="detail">
      <el-card shadow="never" class="summary-card">
        <div class="summary-grid">
          <div class="summary-item">
            <span class="summary-label">状态</span>
            <el-tag :type="statusType" effect="light" size="large">{{ statusLabel }}</el-tag>
          </div>
          <div class="summary-item">
            <span class="summary-label">剩余时间</span>
            <strong :class="{ 'time-over': remainingText() === '已截止' }">{{ remainingText() }}</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">我的提交</span>
            <strong>{{ detail.mySubmissionCount || 0 }} 次</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">我的最高分</span>
            <strong>{{ formatScore(detail.myBestScore) }}</strong>
          </div>
          <div class="summary-item">
            <span class="summary-label">总分</span>
            <strong>{{ formatScore(detail.totalScore) }}</strong>
          </div>
        </div>
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>题目描述</span>
            <el-tag v-if="canSubmit" type="success" effect="plain" size="small">可提交</el-tag>
            <el-tag v-else type="warning" effect="plain" size="small">已截止</el-tag>
          </div>
        </template>
        <p class="description">{{ detail.description || '暂无题目描述' }}</p>
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>提交代码</span>
            <span class="card-hint">支持粘贴源码或上传 .py 文件，大小不超过 1 MB</span>
          </div>
        </template>
        <el-alert
          v-if="!canSubmit"
          class="submit-alert"
          type="warning"
          :closable="false"
          show-icon
          title="作业已截止，不能再提交新代码。"
        />
        <el-input
          v-model="sourceCode"
          class="code-editor"
          type="textarea"
          :rows="14"
          :disabled="!canSubmit"
          resize="vertical"
          spellcheck="false"
          placeholder="在此粘贴 Python 源码，例如：&#10;a, b = map(int, input().split())&#10;print(a + b)"
        />
        <div class="submit-toolbar">
          <div class="upload-area">
            <el-upload
              v-model:file-list="fileList"
              :auto-upload="false"
              :limit="1"
              accept=".py"
              :disabled="!canSubmit"
              :on-change="handleFileChange"
              :on-remove="handleFileRemove"
              :on-exceed="handleFileExceed"
            >
              <el-button :disabled="!canSubmit">选择 .py 文件</el-button>
            </el-upload>
            <span class="upload-hint">
              {{ selectedFile ? `将提交文件：${selectedFile.name}` : '未选择文件时提交编辑区源码' }}
            </span>
          </div>
          <el-button
            type="primary"
            :loading="submitting"
            :disabled="!canSubmit || polling"
            @click="submitCode"
          >
            {{ polling ? '判题中…' : '提交判题' }}
          </el-button>
        </div>
      </el-card>

      <el-card v-if="hasActiveSubmission" shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>
              判题结果
              <span v-if="activeAttemptNo" class="attempt-text">· 第 {{ activeAttemptNo }} 次提交</span>
            </span>
            <el-tag
              v-if="activeStatus"
              :type="submissionStatusTypes[activeStatus.status] || 'info'"
              effect="light"
            >
              {{ submissionStatusLabels[activeStatus.status] || activeStatus.status }}
            </el-tag>
          </div>
        </template>

        <div v-loading="resultLoading" class="result-summary">
          <div class="result-metric">
            <span class="summary-label">功能分</span>
            <strong>{{ formatScore(activeScore) }}</strong>
          </div>
          <div class="result-metric">
            <span class="summary-label">通过用例</span>
            <strong>{{ passedCount }} / {{ results.length }}</strong>
          </div>
          <div class="result-metric result-message">
            <span class="summary-label">判题信息</span>
            <strong>{{ activeStatus?.progressMessage || '-' }}</strong>
          </div>
        </div>

        <el-alert
          v-if="polling"
          class="result-alert"
          type="info"
          :closable="false"
          show-icon
          :title="activeStatus?.progressMessage || '正在判题，请稍候…'"
        />

        <el-empty
          v-if="!resultLoading && results.length === 0 && !polling"
          description="暂无测试用例结果"
        />
        <div v-else class="result-list">
          <div
            v-for="(item, index) in results"
            :key="`${item.testCaseId}-${index}`"
            class="result-item"
          >
            <div class="result-head">
              <div class="result-title">
                <strong>{{ item.testCaseName || `测试用例 ${index + 1}` }}</strong>
                <el-tag v-if="item.hidden" type="info" effect="plain" size="small">隐藏用例</el-tag>
              </div>
              <div class="result-badges">
                <span class="case-score">{{ formatScore(item.score) }} 分</span>
                <el-tag :type="resultStatusTypes[item.status] || 'info'" effect="light">
                  {{ resultStatusLabels[item.status] || item.status }}
                </el-tag>
              </div>
            </div>

            <p v-if="item.hidden" class="hidden-note">
              隐藏用例仅显示通过/失败与得分，不展示输入、期望输出和实际输出。
            </p>
            <template v-else>
              <div class="case-grid">
                <div>
                  <span class="case-label">输入</span>
                  <pre>{{ item.inputData || '（空）' }}</pre>
                </div>
                <div>
                  <span class="case-label">期望输出</span>
                  <pre>{{ item.expectedOutput || '（空）' }}</pre>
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
            </template>
          </div>
        </div>
      </el-card>

      <el-card
        v-if="hasActiveSubmission && (aiReviewLoading || aiReview)"
        v-loading="aiReviewLoading"
        shadow="never"
        class="content-card"
      >
        <template #header>
          <div class="card-header">
            <span>AI 改进建议</span>
            <div class="ai-card-badges">
              <el-tag v-if="isAiHighRisk" type="danger" effect="dark" size="small">高风险</el-tag>
              <el-tag
                v-if="aiReview"
                :type="submissionStatusTypes[aiReview.status] || 'info'"
                effect="light"
                size="small"
              >
                {{ aiStatusLabels[aiReview.status] || aiReview.status }}
              </el-tag>
            </div>
          </div>
        </template>

        <template v-if="aiReview">
          <el-alert
            v-if="aiReview.status === 'PENDING' || aiReview.status === 'RUNNING'"
            type="info"
            :closable="false"
            show-icon
            title="AI 评阅处理中，请稍后刷新查看。"
          />
          <el-alert
            v-else-if="aiReview.status === 'FAILED'"
            type="warning"
            :closable="false"
            show-icon
            title="AI 建议暂不可用，请以教师评语为准。"
          />
          <template v-else-if="aiReview.status === 'SUCCESS'">
            <div class="ai-metrics">
              <div class="ai-metric">
                <span class="summary-label">置信度</span>
                <strong>{{ formatPercent(aiReview.confidence) }}</strong>
              </div>
              <div class="ai-metric">
                <span class="summary-label">风险分</span>
                <div class="ai-risk-value">
                  <strong>{{ formatRisk(aiReview.riskScore) }}</strong>
                  <el-tag v-if="isAiHighRisk" type="danger" effect="dark" size="small">高风险</el-tag>
                </div>
              </div>
            </div>

            <div class="ai-section">
              <span class="case-label">整体评价</span>
              <p class="ai-summary">{{ aiReview.summary || '暂无总结' }}</p>
            </div>

            <div class="ai-section">
              <span class="case-label">分项评价</span>
              <el-empty
                v-if="(aiReview.dimensions || []).length === 0"
                description="暂无分项评价"
              />
              <div v-else class="ai-dimension-list">
                <div
                  v-for="(item, index) in aiReview.dimensions"
                  :key="`${item.rubricItemId}-${index}`"
                  class="ai-dimension-item"
                >
                  <div class="ai-dimension-head">
                    <strong>{{ item.name || '未命名评分点' }}</strong>
                    <span class="ai-dimension-score">
                      {{ formatScore(item.score) }} / {{ formatScore(item.fullScore) }}
                    </span>
                  </div>
                  <p class="ai-dimension-reason">{{ item.reason || '暂无评分理由' }}</p>
                  <p v-if="item.evidence" class="ai-dimension-evidence">依据：{{ item.evidence }}</p>
                </div>
              </div>
            </div>

            <div class="ai-section">
              <span class="case-label">问题与建议</span>
              <p v-if="(aiReview.problems || []).length === 0" class="ai-empty-text">未发现问题</p>
              <div v-else class="ai-problem-list">
                <div
                  v-for="(item, index) in aiReview.problems"
                  :key="index"
                  class="ai-problem-item"
                >
                  <div class="ai-problem-head">
                    <el-tag
                      :type="severityTypes[item.severity] || 'info'"
                      effect="light"
                      size="small"
                    >
                      {{ severityLabels[item.severity] || item.severity || '提示' }}
                    </el-tag>
                    <span v-if="item.line" class="ai-problem-line">第 {{ item.line }} 行</span>
                  </div>
                  <p class="ai-problem-text">{{ item.problem || '未提供问题描述' }}</p>
                  <p class="ai-problem-suggestion">建议：{{ item.suggestion || '请结合教师评语进一步改进' }}</p>
                </div>
              </div>
            </div>
          </template>
        </template>
        <el-empty v-else description="暂无 AI 评阅结果" />
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>公开测试用例</span>
            <span class="card-hint">隐藏用例不会展示</span>
          </div>
        </template>
        <el-empty v-if="sampleTestCases.length === 0" description="暂无公开测试用例" />
        <div v-else class="case-list">
          <div v-for="(item, index) in sampleTestCases" :key="`${item.name}-${index}`" class="case-item">
            <div class="case-head">
              <strong>{{ item.name }}</strong>
              <el-tag type="info" effect="plain" size="small">{{ formatScore(item.score) }} 分</el-tag>
            </div>
            <div class="case-grid">
              <div>
                <span class="case-label">输入</span>
                <pre>{{ item.inputData || '（空）' }}</pre>
              </div>
              <div>
                <span class="case-label">期望输出</span>
                <pre>{{ item.expectedOutput }}</pre>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>我的提交记录</span>
            <span class="card-hint">按提交次数倒序</span>
          </div>
        </template>
        <el-table :data="submissions" border empty-text="暂无提交记录">
          <el-table-column prop="attemptNo" label="第几次" width="100" align="center" />
          <el-table-column label="状态" width="120" align="center">
            <template #default="{ row }">
              <el-tag :type="submissionStatusTypes[row.status] || 'info'" effect="light">
                {{ submissionStatusLabels[row.status] || row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="submittedAt" label="提交时间" min-width="180" />
          <el-table-column label="操作" width="130" align="center">
            <template #default="{ row }">
              <el-button
                link
                type="primary"
                :loading="activeSubmissionId === row.id && resultLoading"
                @click="viewSubmission(row)"
              >
                查看结果
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="作业不存在或不可见">
      <el-button type="primary" @click="goBack">返回作业列表</el-button>
    </el-empty>
  </section>
</template>

<style scoped>
.eyebrow {
  margin: 0 0 10px;
  color: #0f9f7f;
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

.summary-card,
.content-card {
  margin-bottom: 18px;
  border-color: #d8e8e3;
  border-radius: 16px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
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
  color: #0f172a;
  font-size: 18px;
}

.time-over {
  color: #dc2626 !important;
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

.description {
  margin: 0;
  color: #334155;
  font-size: 14px;
  line-height: 1.9;
  white-space: pre-wrap;
}

.submit-alert {
  margin-bottom: 14px;
}

.code-editor :deep(.el-textarea__inner) {
  padding: 14px 16px;
  border-radius: 12px;
  background: #0f172a;
  color: #d1fae5;
  font-family: 'Cascadia Code', Consolas, monospace;
  font-size: 13px;
  line-height: 1.65;
  tab-size: 4;
}

.submit-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
}

.upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.upload-hint {
  overflow: hidden;
  color: #94a3b8;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attempt-text {
  color: #94a3b8;
  font-size: 13px;
  font-weight: 400;
}

.result-summary {
  display: grid;
  grid-template-columns: 120px 120px minmax(0, 1fr);
  gap: 18px;
  margin-bottom: 16px;
}

.result-metric {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.result-metric strong {
  color: #0f172a;
  font-size: 16px;
}

.result-message strong {
  font-size: 14px;
  font-weight: 600;
}

.result-alert {
  margin-bottom: 14px;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.result-item {
  padding: 14px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.result-title,
.result-badges {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #0f172a;
}

.case-score {
  color: #64748b;
  font-size: 12px;
}

.hidden-note {
  margin: 0;
  color: #64748b;
  font-size: 13px;
}

.case-error {
  margin-top: 12px;
}

.case-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.case-item {
  padding: 14px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.case-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
  color: #0f172a;
}

.case-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.case-label {
  display: block;
  margin-bottom: 6px;
  color: #64748b;
  font-size: 12px;
}

pre {
  margin: 0;
  padding: 10px 12px;
  overflow-x: auto;
  border-radius: 8px;
  background: #0f172a;
  color: #d1fae5;
  font-family: 'Cascadia Code', Consolas, monospace;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
}

.ai-card-badges {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.ai-metric {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 12px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.ai-metric strong {
  color: #0f172a;
  font-size: 15px;
}

.ai-risk-value {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-section {
  margin-top: 16px;
}

.ai-summary,
.ai-dimension-reason,
.ai-problem-text,
.ai-problem-suggestion {
  margin: 8px 0 0;
  color: #334155;
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
}

.ai-dimension-list,
.ai-problem-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 8px;
}

.ai-dimension-item,
.ai-problem-item {
  padding: 12px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.ai-dimension-head,
.ai-problem-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: #0f172a;
}

.ai-dimension-score {
  color: #0f9f7f;
  font-weight: 700;
}

.ai-dimension-evidence,
.ai-problem-line {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 12px;
}

.ai-problem-suggestion {
  color: #0f766e;
}

.ai-empty-text {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 13px;
}

@media (max-width: 900px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .submit-toolbar,
  .upload-area,
  .result-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .result-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .result-message {
    grid-column: 1 / -1;
  }

  .case-grid,
  .ai-metrics {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>