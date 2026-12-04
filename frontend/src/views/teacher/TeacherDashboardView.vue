<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchAssignments } from '@/api/assignment'
import { fetchReviewQueue } from '@/api/review'
import { fetchTeacherStats } from '@/api/stats'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user || {})

const statsLoading = ref(false)
const stats = ref(null)
const queueLoading = ref(false)
const queue = ref([])
const assignmentLoading = ref(false)
const assignments = ref([])

const statusLabels = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  CLOSED: '已关闭'
}

const statusTypes = {
  DRAFT: 'info',
  PUBLISHED: 'success',
  CLOSED: 'warning'
}

const triggerLabels = {
  EXECUTION_ERROR: '执行异常',
  RISK_HIGH: '风险分偏高',
  AI_CONFLICT: '结论冲突',
  MANUAL: '人工发起'
}

function formatStat(value) {
  if (value === null || value === undefined) return '--'
  return value
}

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(1)
}

function formatRisk(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(3)
}

async function loadStats() {
  statsLoading.value = true
  try {
    const response = await fetchTeacherStats()
    stats.value = response.data || null
  } catch (error) {
    stats.value = null
    ElMessage.error(error.message || '加载首页统计失败')
  } finally {
    statsLoading.value = false
  }
}

async function loadQueue() {
  queueLoading.value = true
  try {
    const response = await fetchReviewQueue({ page: 1, size: 5 })
    queue.value = response.data?.records || []
  } catch (error) {
    queue.value = []
  } finally {
    queueLoading.value = false
  }
}

async function loadAssignments() {
  assignmentLoading.value = true
  try {
    const response = await fetchAssignments({ page: 1, size: 5 })
    assignments.value = response.data?.records || []
  } catch (error) {
    assignments.value = []
  } finally {
    assignmentLoading.value = false
  }
}

function goReview(row) {
  router.push(`/teacher/reviews/${row.submissionId}`)
}

function goAssignment(row) {
  router.push(`/teacher/assignments/edit/${row.id}`)
}

onMounted(() => {
  loadStats()
  loadQueue()
  loadAssignments()
})
</script>

<template>
  <section class="dashboard-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">TEACHER WORKSPACE</p>
        <h1>教师工作台</h1>
        <p class="subtitle">
          {{ user.realName || user.username }}，这里汇总课程、作业、复核与成绩概况。
        </p>
      </div>
      <div class="heading-actions">
        <el-button type="primary" @click="router.push('/teacher/assignments/edit')">新建作业</el-button>
        <el-button @click="router.push('/teacher/courses')">课程管理</el-button>
      </div>
    </div>

    <div v-loading="statsLoading" class="stat-grid">
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">我的课程</div>
        <div class="stat-value">{{ formatStat(stats?.courseCount) }}</div>
        <div class="stat-note">未删除的课程总数</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">进行中作业</div>
        <div class="stat-value">{{ formatStat(stats?.activeAssignmentCount) }}</div>
        <div class="stat-note">状态为已发布的作业</div>
      </el-card>
      <el-card shadow="never" class="stat-card stat-card--warning">
        <div class="stat-label">待复核</div>
        <div class="stat-value">{{ formatStat(stats?.pendingReviewCount) }}</div>
        <div class="stat-note">高风险、执行异常或 AI 冲突</div>
      </el-card>
      <el-card shadow="never" class="stat-card stat-card--success">
        <div class="stat-label">平均分</div>
        <div class="stat-value">{{ stats ? formatScore(stats.averageScore) : '--' }}</div>
        <div class="stat-note">已发布成绩的平均分</div>
      </el-card>
    </div>

    <div class="content-grid">
      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <div>
              <strong>待复核提交</strong>
              <small>最近 5 条</small>
            </div>
            <el-button link type="primary" @click="router.push('/teacher/reviews')">查看全部</el-button>
          </div>
        </template>
        <el-table
          v-loading="queueLoading"
          :data="queue"
          size="small"
          empty-text="暂无待复核提交"
          @row-click="goReview"
        >
          <el-table-column prop="studentName" label="学生" width="90" />
          <el-table-column prop="assignmentTitle" label="作业" min-width="150" show-overflow-tooltip />
          <el-table-column label="风险分" width="90" align="center">
            <template #default="{ row }">{{ formatRisk(row.riskScore) }}</template>
          </el-table-column>
          <el-table-column label="触发原因" width="110">
            <template #default="{ row }">
              <el-tag size="small" type="warning" effect="plain">
                {{ triggerLabels[row.triggerReason] || row.triggerReason }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card shadow="never" class="content-card">
        <template #header>
          <div class="card-header">
            <div>
              <strong>最近作业</strong>
              <small>最近 5 条</small>
            </div>
            <el-button link type="primary" @click="router.push('/teacher/assignments')">查看全部</el-button>
          </div>
        </template>
        <el-table
          v-loading="assignmentLoading"
          :data="assignments"
          size="small"
          empty-text="暂无作业"
          @row-click="goAssignment"
        >
          <el-table-column prop="title" label="作业标题" min-width="170" show-overflow-tooltip />
          <el-table-column prop="clazzName" label="班级" width="120" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="statusTypes[row.status] || 'info'" effect="light">
                {{ statusLabels[row.status] || row.status }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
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
  margin-bottom: 24px;
}

.heading-actions {
  display: flex;
  gap: 10px;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: clamp(30px, 4vw, 44px);
  letter-spacing: -0.03em;
}

.subtitle {
  margin: 10px 0 0;
  color: #64748b;
  font-size: 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.stat-card--warning {
  border-color: #fde3c1;
}

.stat-card--success {
  border-color: #ccecdf;
}

.stat-label {
  color: #94a3b8;
  font-size: 12px;
}

.stat-value {
  margin-top: 10px;
  color: #0f172a;
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.stat-note {
  margin-top: 8px;
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.5;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  margin-top: 20px;
}

.content-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.card-header small {
  margin-left: 8px;
  color: #94a3b8;
}

:deep(.el-table__row) {
  cursor: pointer;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .stat-grid,
  .content-grid {
    grid-template-columns: 1fr;
  }
}
</style>
