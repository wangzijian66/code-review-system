<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchAssignments } from '@/api/assignment'
import { fetchReviewQueue } from '@/api/review'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const assignmentId = ref(null)
const riskLevel = ref('')
const assignmentOptions = ref([])

const riskOptions = [
  { value: 'HIGH', label: '高风险' },
  { value: 'MEDIUM', label: '中风险' },
  { value: 'LOW', label: '低风险' }
]

const triggerReasonLabels = {
  EXECUTION_ERROR: '执行异常',
  RISK_HIGH: '风险分偏高',
  AI_CONFLICT: '结论冲突',
  MANUAL: '人工发起'
}

const triggerReasonTypes = {
  EXECUTION_ERROR: 'danger',
  RISK_HIGH: 'danger',
  AI_CONFLICT: 'warning',
  MANUAL: 'info'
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

async function loadAssignmentOptions() {
  try {
    const response = await fetchAssignments({ page: 1, size: 100 })
    assignmentOptions.value = response.data?.records || []
  } catch (error) {
    assignmentOptions.value = []
  }
}

async function loadQueue() {
  loading.value = true
  try {
    const response = await fetchReviewQueue({
      page: current.value,
      size: size.value,
      assignmentId: assignmentId.value || undefined,
      riskLevel: riskLevel.value || undefined
    })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载复核队列失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadQueue()
}

function handleReset() {
  assignmentId.value = null
  riskLevel.value = ''
  current.value = 1
  loadQueue()
}

function handleSizeChange() {
  current.value = 1
  loadQueue()
}

function goReview(row) {
  router.push(`/teacher/reviews/${row.submissionId}`)
}

onMounted(() => {
  loadAssignmentOptions()
  loadQueue()
})
</script>

<template>
  <section class="reviews-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 08 · REVIEW QUEUE</p>
        <h1>复核队列</h1>
        <p class="subtitle">聚合执行异常、风险分偏高与结论冲突的提交，默认只展示待复核数据。</p>
      </div>
      <el-button :loading="loading" @click="loadQueue">刷新</el-button>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <div class="filter-row">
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
          <el-select v-model="riskLevel" class="risk-select" clearable placeholder="全部风险等级">
            <el-option
              v-for="item in riskOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <span class="page-total">共 {{ total }} 条待复核提交</span>
      </div>

      <el-table v-loading="loading" :data="records" border empty-text="暂无待复核提交">
        <el-table-column prop="submissionId" label="提交 ID" width="100" align="center" />
        <el-table-column prop="studentName" label="学生" width="120" />
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="assignmentTitle" label="作业" min-width="200" show-overflow-tooltip />
        <el-table-column label="功能分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.functionalScore) }}</template>
        </el-table-column>
        <el-table-column label="AI 分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.aiScore) }}</template>
        </el-table-column>
        <el-table-column label="风险分" width="150" align="center">
          <template #default="{ row }">
            <span>{{ formatRisk(row.riskScore) }}</span>
            <el-tag v-if="isHighRisk(row.riskScore)" class="risk-tag" type="danger" effect="dark" size="small">
              高风险
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="触发原因" width="130" align="center">
          <template #default="{ row }">
            <el-tag :type="triggerReasonTypes[row.triggerReason] || 'info'" effect="light">
              {{ triggerReasonLabels[row.triggerReason] || row.triggerReason || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submittedAt" label="提交时间" min-width="170" />
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goReview(row)">去复核</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadQueue"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>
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

.data-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.assignment-select {
  width: 240px;
}

.risk-select {
  width: 150px;
}

.risk-tag {
  margin-left: 6px;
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

@media (max-width: 900px) {
  .page-heading,
  .toolbar,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .assignment-select,
  .risk-select {
    width: 100%;
  }
}
</style>