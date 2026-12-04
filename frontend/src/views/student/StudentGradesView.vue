<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchMyGrades } from '@/api/grade'
import { fetchSubmissionResults } from '@/api/submission'
import { fetchSubmissionAiReview } from '@/api/aiReview'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)

const drawerVisible = ref(false)
const feedbackLoading = ref(false)
const currentGrade = ref(null)
const feedbackResults = ref([])
const feedbackAiReview = ref(null)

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

async function loadGrades() {
  loading.value = true
  try {
    const response = await fetchMyGrades({ page: current.value, size: size.value })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载我的成绩失败')
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  current.value = 1
  loadGrades()
}

async function openFeedback(row) {
  if (!row.submissionId) {
    ElMessage.warning('该成绩尚未关联提交，暂无反馈详情')
    return
  }
  currentGrade.value = row
  drawerVisible.value = true
  feedbackLoading.value = true
  feedbackResults.value = []
  feedbackAiReview.value = null
  try {
    const [resultOutcome, aiOutcome] = await Promise.allSettled([
      fetchSubmissionResults(row.submissionId),
      fetchSubmissionAiReview(row.submissionId)
    ])
    if (resultOutcome.status === 'fulfilled') {
      feedbackResults.value = resultOutcome.value.data || []
    }
    if (aiOutcome.status === 'fulfilled') {
      feedbackAiReview.value = aiOutcome.value.data || null
    } else {
      const error = aiOutcome.reason
      const notFound = error?.response?.status === 404 || error?.code === 40400
      if (!notFound) {
        ElMessage.warning(error?.message || '加载 AI 评阅失败')
      }
      feedbackAiReview.value = null
    }
  } finally {
    feedbackLoading.value = false
  }
}

onMounted(loadGrades)
</script>

<template>
  <section class="grades-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT · GRADES</p>
        <h1>我的成绩</h1>
        <p class="subtitle">仅展示教师已发布的成绩，可查看教师评语与 AI 改进建议。</p>
      </div>
      <el-tag type="success" effect="plain" size="large">仅本人可见</el-tag>
    </div>

    <el-card shadow="never" class="data-card">
      <el-table v-loading="loading" :data="records" border empty-text="暂无已发布成绩">
        <el-table-column prop="assignmentTitle" label="作业" min-width="220" show-overflow-tooltip />
        <el-table-column prop="courseName" label="课程" min-width="160" show-overflow-tooltip />
        <el-table-column label="最终成绩" width="110" align="center">
          <template #default="{ row }">
            <strong class="final-score">{{ formatScore(row.score) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="功能分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.functionalScore) }}</template>
        </el-table-column>
        <el-table-column label="AI 分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.aiScore) }}</template>
        </el-table-column>
        <el-table-column prop="publishedAt" label="发布时间" min-width="170">
          <template #default="{ row }">{{ row.publishedAt || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openFeedback(row)">查看反馈</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条成绩</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadGrades"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-drawer v-model="drawerVisible" title="成绩反馈" size="560px">
      <div v-loading="feedbackLoading" class="feedback-body">
        <template v-if="currentGrade">
          <div class="feedback-summary">
            <div>
              <span class="summary-label">作业</span>
              <strong>{{ currentGrade.assignmentTitle || '-' }}</strong>
            </div>
            <div class="score-box">
              <span class="summary-label">最终成绩</span>
              <strong class="big-score">{{ formatScore(currentGrade.score) }}</strong>
            </div>
          </div>

          <div class="feedback-section">
            <h3>教师评语</h3>
            <p class="comment-text">{{ currentGrade.comment || '教师未填写评语' }}</p>
          </div>

          <div class="feedback-section">
            <h3>测试用例情况</h3>
            <el-empty v-if="!feedbackResults.length" description="暂无测试结果" :image-size="64" />
            <div v-else class="result-list">
              <div v-for="item in feedbackResults" :key="item.id" class="result-item">
                <div class="result-head">
                  <div class="result-title">
                    <strong>{{ item.testCaseName || `用例 ${item.testCaseId}` }}</strong>
                    <el-tag v-if="item.hidden" type="info" effect="plain" size="small">隐藏用例</el-tag>
                  </div>
                  <el-tag :type="resultStatusTypes[item.status] || 'info'" effect="light">
                    {{ resultStatusLabels[item.status] || item.status }}
                  </el-tag>
                </div>
                <template v-if="!item.hidden">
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
                </template>
                <p v-if="item.errorMessage" class="case-error-text">{{ item.errorMessage }}</p>
              </div>
            </div>
          </div>

          <div class="feedback-section">
            <h3>AI 分项评价与改进建议</h3>
            <el-empty v-if="!feedbackAiReview" description="暂无 AI 评阅结果" :image-size="64" />
            <template v-else>
              <p v-if="feedbackAiReview.summary" class="summary-text">{{ feedbackAiReview.summary }}</p>
              <div v-if="feedbackAiReview.dimensions?.length" class="dimension-list">
                <div v-for="(item, index) in feedbackAiReview.dimensions" :key="index" class="dimension-item">
                  <div class="dimension-head">
                    <strong>{{ item.name || `维度 ${index + 1}` }}</strong>
                    <span class="dimension-score">{{ formatScore(item.score) }} / {{ formatScore(item.fullScore) }}</span>
                  </div>
                  <p v-if="item.reason" class="dimension-reason">{{ item.reason }}</p>
                </div>
              </div>
              <div v-if="feedbackAiReview.problems?.length" class="problem-list">
                <div v-for="(item, index) in feedbackAiReview.problems" :key="index" class="problem-item">
                  <div class="problem-head">
                    <el-tag :type="severityTypes[item.severity] || 'info'" effect="light" size="small">
                      {{ severityLabels[item.severity] || item.severity || '提示' }}
                    </el-tag>
                    <span v-if="item.line" class="problem-line">第 {{ item.line }} 行</span>
                  </div>
                  <p class="problem-text">{{ item.problem || '未提供问题描述' }}</p>
                  <p class="problem-suggestion">建议：{{ item.suggestion || '请结合教师评语进一步改进' }}</p>
                </div>
              </div>
            </template>
          </div>
        </template>
      </div>
    </el-drawer>
  </section>
</template>

<style scoped>
.eyebrow {
  margin: 0 0 10px;
  color: #059669;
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

.data-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.final-score {
  color: #059669;
  font-size: 15px;
}

.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 18px;
}

.page-total {
  color: #94a3b8;
  font-size: 13px;
}

.feedback-body {
  min-height: 120px;
}

.feedback-summary {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.feedback-summary > div {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.summary-label {
  color: #94a3b8;
  font-size: 12px;
}

.feedback-summary strong {
  color: #0f172a;
  font-size: 15px;
}

.score-box {
  align-items: flex-end;
}

.big-score {
  color: #059669 !important;
  font-size: 26px !important;
  line-height: 1;
}

.feedback-section {
  margin-top: 22px;
}

.feedback-section h3 {
  margin: 0 0 10px;
  color: #0f172a;
  font-size: 14px;
}

.comment-text,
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

.result-list,
.dimension-list,
.problem-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.result-item,
.dimension-item,
.problem-item {
  padding: 10px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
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
  gap: 8px;
  margin-top: 8px;
}

.case-label {
  display: block;
  margin-bottom: 4px;
  color: #64748b;
  font-size: 12px;
}

.case-block {
  margin: 0;
  padding: 8px 10px;
  max-height: 100px;
  overflow: auto;
  border-radius: 8px;
  background: #0f172a;
  color: #d1fae5;
  font-size: 11px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.case-error {
  margin-top: 8px;
}

.case-error-text {
  margin: 8px 0 0;
  color: #b91c1c;
  font-size: 12px;
}

.dimension-score {
  color: #059669;
  font-weight: 700;
}

.problem-line {
  color: #64748b;
  font-size: 12px;
}

.problem-suggestion {
  margin-top: 6px;
  color: #0f766e;
}

@media (max-width: 900px) {
  .page-heading,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>