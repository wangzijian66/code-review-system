<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchStudentAssignment } from '@/api/assignment'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const detail = ref(null)
const now = ref(Date.now())
let timer = null

const rubrics = computed(() => detail.value?.rubrics || [])
const sampleTestCases = computed(() => detail.value?.sampleTestCases || [])
const submissions = computed(() => detail.value?.mySubmissions || [])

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

function typeLabel(value) {
  return typeLabels[value] || value || '-'
}

async function loadDetail() {
  loading.value = true
  try {
    const response = await fetchStudentAssignment(route.params.id)
    detail.value = response.data || null
  } catch (error) {
    detail.value = null
    ElMessage.error(error.message || '加载作业详情失败')
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push('/student/assignments')
}

onMounted(() => {
  loadDetail()
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
})

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer)
  }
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
            <el-tag v-if="detail.canSubmit" type="success" effect="plain" size="small">可提交</el-tag>
            <el-tag v-else type="warning" effect="plain" size="small">已截止</el-tag>
          </div>
        </template>
        <p class="description">{{ detail.description || '暂无题目描述' }}</p>
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <span>评分点</span>
            <span class="card-hint">共 {{ rubrics.length }} 项</span>
          </div>
        </template>
        <el-table :data="rubrics" border empty-text="暂无评分点">
          <el-table-column prop="name" label="名称" min-width="150" />
          <el-table-column prop="description" label="说明" min-width="220" show-overflow-tooltip />
          <el-table-column label="类型" width="120">
            <template #default="{ row }">{{ typeLabel(row.type) }}</template>
          </el-table-column>
          <el-table-column label="分值" width="100" align="center">
            <template #default="{ row }">{{ formatScore(row.score) }}</template>
          </el-table-column>
          <el-table-column label="权重" width="100" align="center">
            <template #default="{ row }">{{ row.weight }}</template>
          </el-table-column>
        </el-table>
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
        </el-table>
        <el-alert
          class="step-note"
          type="info"
          :closable="false"
          show-icon
          title="代码提交与自动判题将在步骤 6 接入，本步骤先完成作业查看。"
        />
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

.step-note {
  margin-top: 16px;
}

@media (max-width: 900px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .case-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
