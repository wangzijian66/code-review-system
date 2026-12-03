<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchStudentAssignments } from '@/api/assignment'
import { fetchMySubmissions } from '@/api/submission'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const assignmentId = ref(null)
const assignmentOptions = ref([])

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

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

async function loadAssignmentOptions() {
  try {
    const response = await fetchStudentAssignments({ page: 1, size: 100 })
    assignmentOptions.value = response.data?.records || []
  } catch (error) {
    assignmentOptions.value = []
  }
}

async function loadSubmissions() {
  loading.value = true
  try {
    const response = await fetchMySubmissions({
      page: current.value,
      size: size.value,
      assignmentId: assignmentId.value || undefined
    })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载提交记录失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadSubmissions()
}

function handleReset() {
  assignmentId.value = null
  current.value = 1
  loadSubmissions()
}

function handleSizeChange() {
  current.value = 1
  loadSubmissions()
}

function viewSubmission(row) {
  router.push({
    path: `/student/assignments/${row.assignmentId}`,
    query: { submissionId: String(row.id) }
  })
}

onMounted(() => {
  loadAssignmentOptions()
  loadSubmissions()
})
</script>

<template>
  <section class="submissions-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT · SUBMISSIONS</p>
        <h1>我的提交</h1>
        <p class="subtitle">查看历次代码提交、判题状态和功能得分。</p>
      </div>
      <el-tag type="success" effect="plain" size="large">仅本人可见</el-tag>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <el-select
          v-model="assignmentId"
          class="assignment-select"
          clearable
          filterable
          placeholder="全部作业"
        >
          <el-option
            v-for="item in assignmentOptions"
            :key="item.id"
            :label="item.title"
            :value="item.id"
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
        empty-text="暂无提交记录"
      >
        <el-table-column prop="assignmentTitle" label="作业" min-width="220" show-overflow-tooltip />
        <el-table-column prop="attemptNo" label="第几次" width="100" align="center" />
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="submissionStatusTypes[row.status] || 'info'" effect="light">
              {{ submissionStatusLabels[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="功能分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.functionalScore) }}</template>
        </el-table-column>
        <el-table-column prop="fileName" label="文件名" min-width="150" show-overflow-tooltip />
        <el-table-column prop="submittedAt" label="提交时间" width="180" />
        <el-table-column label="操作" width="130" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewSubmission(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条提交</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadSubmissions"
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

.assignment-select {
  width: 280px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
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

  .assignment-select {
    width: 100%;
  }
}
</style>