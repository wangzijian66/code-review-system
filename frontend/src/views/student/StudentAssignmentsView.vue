<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchStudentAssignments } from '@/api/assignment'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user || {})

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const status = ref('')
const now = ref(Date.now())
let timer = null

const statusOptions = [
  { value: 'PUBLISHED', label: '进行中' },
  { value: 'CLOSED', label: '已截止' }
]

function parseDate(value) {
  if (!value) return null
  const date = new Date(value.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

function statusLabel(value) {
  return value === 'CLOSED' ? '已截止' : '进行中'
}

function statusType(value) {
  return value === 'CLOSED' ? 'warning' : 'success'
}

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

function remainingText(row) {
  const deadline = parseDate(row.deadline)
  if (!deadline) return '-'
  const diff = deadline.getTime() - now.value
  if (diff <= 0) return '已截止'
  const totalSeconds = Math.floor(diff / 1000)
  const days = Math.floor(totalSeconds / 86400)
  const hours = Math.floor((totalSeconds % 86400) / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  if (days > 0) return `${days} 天 ${hours} 小时`
  if (hours > 0) return `${hours} 小时 ${minutes} 分`
  return `${minutes} 分 ${seconds} 秒`
}

async function loadAssignments() {
  loading.value = true
  try {
    const response = await fetchStudentAssignments({
      page: current.value,
      size: size.value,
      status: status.value || undefined
    })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载作业失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadAssignments()
}

function handleReset() {
  status.value = ''
  current.value = 1
  loadAssignments()
}

function handleSizeChange() {
  current.value = 1
  loadAssignments()
}

function goDetail(row) {
  router.push(`/student/assignments/${row.id}`)
}

onMounted(() => {
  loadAssignments()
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
  <section class="assignments-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT · ASSIGNMENTS</p>
        <h1>我的作业</h1>
        <p class="subtitle">
          {{ user.realName || user.username }}，这里只显示本班已发布的作业。
          <template v-if="user.clazzName">当前班级：{{ user.clazzName }}。</template>
        </p>
      </div>
      <el-tag type="success" effect="plain" size="large">仅本班可见</el-tag>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <el-select v-model="status" class="status-select" clearable placeholder="全部状态">
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <div class="toolbar-actions">
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="records"
        row-key="id"
        border
        empty-text="暂无已发布作业"
      >
        <el-table-column prop="title" label="作业标题" min-width="210">
          <template #default="{ row }">
            <button class="title-link" type="button" @click="goDetail(row)">{{ row.title }}</button>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deadline" label="截止时间" width="180" />
        <el-table-column label="剩余时间" width="150">
          <template #default="{ row }">
            <span :class="{ 'time-over': remainingText(row) === '已截止' }">
              {{ remainingText(row) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="总分" width="80" align="center">
          <template #default="{ row }">{{ formatScore(row.totalScore) }}</template>
        </el-table-column>
        <el-table-column prop="mySubmissionCount" label="提交次数" width="90" align="center" />
        <el-table-column label="最高分" width="90" align="center">
          <template #default="{ row }">{{ formatScore(row.myBestScore) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条作业</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadAssignments"
          @size-change="handleSizeChange"
        />
      </div>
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
  border-color: #d8e8e3;
  border-radius: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.status-select {
  width: 160px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #0b7f66;
  font: inherit;
  font-weight: 600;
  text-align: left;
  cursor: pointer;
}

.title-link:hover {
  text-decoration: underline;
}

.time-over {
  color: #dc2626;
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

@media (max-width: 820px) {
  .page-heading,
  .toolbar,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .status-select {
    width: 100%;
  }
}
</style>
