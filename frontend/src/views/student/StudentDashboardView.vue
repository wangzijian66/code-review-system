<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchStudentAssignments } from '@/api/assignment'
import { fetchStudentStats } from '@/api/stats'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user || {})

const statsLoading = ref(false)
const stats = ref(null)
const assignmentLoading = ref(false)
const assignments = ref([])

function formatStat(value) {
  if (value === null || value === undefined) return '--'
  return value
}

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(1)
}

function statusLabel(value) {
  return value === 'CLOSED' ? '已截止' : '进行中'
}

function statusType(value) {
  return value === 'CLOSED' ? 'warning' : 'success'
}

async function loadStats() {
  statsLoading.value = true
  try {
    const response = await fetchStudentStats()
    stats.value = response.data || null
  } catch (error) {
    stats.value = null
    ElMessage.error(error.message || '加载首页统计失败')
  } finally {
    statsLoading.value = false
  }
}

async function loadAssignments() {
  assignmentLoading.value = true
  try {
    const response = await fetchStudentAssignments({ page: 1, size: 5 })
    assignments.value = response.data?.records || []
  } catch (error) {
    assignments.value = []
  } finally {
    assignmentLoading.value = false
  }
}

function goDetail(row) {
  router.push(`/student/assignments/${row.id}`)
}

onMounted(() => {
  loadStats()
  loadAssignments()
})
</script>

<template>
  <section class="dashboard-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT WORKSPACE</p>
        <h1>学生首页</h1>
        <p class="subtitle">
          {{ user.realName || user.username }}，查看待完成作业、提交进度与成绩概况。
          <template v-if="user.clazzName">当前班级：{{ user.clazzName }}。</template>
        </p>
      </div>
      <div class="heading-actions">
        <el-button type="primary" @click="router.push('/student/assignments')">去写作业</el-button>
        <el-button @click="router.push('/student/grades')">查看成绩</el-button>
      </div>
    </div>

    <div v-loading="statsLoading" class="stat-grid">
      <el-card shadow="never" class="stat-card stat-card--warning">
        <div class="stat-label">待完成作业</div>
        <div class="stat-value">{{ formatStat(stats?.pendingAssignmentCount) }}</div>
        <div class="stat-note">已发布、未截止且尚未提交</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">已提交作业</div>
        <div class="stat-value">{{ formatStat(stats?.submittedCount) }}</div>
        <div class="stat-note">按作业去重统计</div>
      </el-card>
      <el-card shadow="never" class="stat-card stat-card--success">
        <div class="stat-label">平均分</div>
        <div class="stat-value">{{ stats ? formatScore(stats.averageScore) : '--' }}</div>
        <div class="stat-note">已发布成绩的平均分</div>
      </el-card>
    </div>

    <el-card shadow="never" class="content-card">
      <template #header>
        <div class="card-header">
          <div>
            <strong>最近作业</strong>
            <small>最近 5 条</small>
          </div>
          <el-button link type="primary" @click="router.push('/student/assignments')">查看全部</el-button>
        </div>
      </template>
      <el-table
        v-loading="assignmentLoading"
        :data="assignments"
        empty-text="暂无已发布作业"
        @row-click="goDetail"
      >
        <el-table-column prop="title" label="作业标题" min-width="200">
          <template #default="{ row }">
            <button class="title-link" type="button" @click.stop="goDetail(row)">{{ row.title }}</button>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deadline" label="截止时间" width="180" />
        <el-table-column label="我的提交" width="100" align="center">
          <template #default="{ row }">{{ row.mySubmissionCount || 0 }} 次</template>
        </el-table-column>
        <el-table-column label="最高分" width="90" align="center">
          <template #default="{ row }">{{ formatScore(row.myBestScore) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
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
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  border-color: #d8e8e3;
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

.content-card {
  margin-top: 20px;
  border-color: #d8e8e3;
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

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #0b7f66;
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

:deep(.el-table__row) {
  cursor: pointer;
}

@media (max-width: 900px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .stat-grid {
    grid-template-columns: 1fr;
  }
}
</style>
