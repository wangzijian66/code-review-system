<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchAiReviews, triggerAiReview } from '@/api/aiReview'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const status = ref('')
const submissionId = ref('')
const triggering = ref(false)

const statusOptions = [
  { value: 'PENDING', label: '排队中' },
  { value: 'RUNNING', label: '评阅中' },
  { value: 'SUCCESS', label: '成功' },
  { value: 'FAILED', label: '失败' }
]

const statusLabels = {
  PENDING: '排队中',
  RUNNING: '评阅中',
  SUCCESS: '成功',
  FAILED: '失败'
}

const statusTypes = {
  PENDING: 'info',
  RUNNING: 'primary',
  SUCCESS: 'success',
  FAILED: 'danger'
}

async function loadReviews() {
  loading.value = true
  try {
    const response = await fetchAiReviews({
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
    ElMessage.error(error.message || '加载 AI 评阅列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadReviews()
}

function handleSizeChange() {
  current.value = 1
  loadReviews()
}

function formatPercent(value) {
  if (value === null || value === undefined) return '-'
  return `${(Number(value) * 100).toFixed(0)}%`
}

function formatRisk(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(3)
}

function isHighRisk(value) {
  return value !== null && value !== undefined && Number(value) >= 0.6
}

function formatCost(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(6)
}

function goDetail(row) {
  router.push(`/teacher/ai-reviews/${row.submissionId}`)
}

async function handleTrigger() {
  const id = Number(submissionId.value)
  if (!Number.isInteger(id) || id <= 0) {
    ElMessage.warning('请输入正确的提交 ID')
    return
  }
  triggering.value = true
  try {
    const response = await triggerAiReview(id)
    const data = response.data || {}
    if (data.status === 'PENDING' || data.status === 'RUNNING') {
      ElMessage.success(`AI 评阅任务已就绪（${statusLabels[data.status] || data.status}）`)
    } else {
      ElMessage.success('AI 评阅已触发')
    }
    submissionId.value = ''
    await loadReviews()
    router.push(`/teacher/ai-reviews/${id}`)
  } catch (error) {
    ElMessage.error(error.message || '触发 AI 评阅失败')
  } finally {
    triggering.value = false
  }
}

onMounted(loadReviews)
</script>

<template>
  <section class="reviews-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 07 · AI REVIEW</p>
        <h1>AI 评阅</h1>
        <p class="subtitle">查看 DeepSeek 结构化评阅结果与风险分，按提交 ID 发起或重新生成评阅。</p>
      </div>
      <el-button :loading="loading" @click="loadReviews">刷新</el-button>
    </div>

    <el-card shadow="never" class="trigger-card">
      <div class="trigger-row">
        <div class="trigger-text">
          <strong>按提交 ID 发起评阅</strong>
          <span>仅支持本人课程下判题成功的提交；已有排队或评阅中的任务会直接返回。</span>
        </div>
        <div class="trigger-actions">
          <el-input
            v-model="submissionId"
            class="submission-input"
            placeholder="提交 ID，例如 10"
            clearable
            @keyup.enter="handleTrigger"
          />
          <el-button type="primary" :loading="triggering" @click="handleTrigger">
            发起评阅
          </el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <div class="filter-row">
          <el-select v-model="status" class="status-select" clearable placeholder="全部状态">
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
        </div>
        <span class="page-total">共 {{ total }} 条评阅记录</span>
      </div>

      <el-table v-loading="loading" :data="records" border empty-text="暂无 AI 评阅记录">
        <el-table-column prop="id" label="评阅 ID" width="100" align="center" />
        <el-table-column label="提交 ID" width="110" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">{{ row.submissionId }}</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="model" label="模型" min-width="140" />
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTypes[row.status] || 'info'" effect="light">
              {{ statusLabels[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="置信度" width="100" align="center">
          <template #default="{ row }">{{ formatPercent(row.confidence) }}</template>
        </el-table-column>
        <el-table-column label="风险分" width="150" align="center">
          <template #default="{ row }">
            <span>{{ formatRisk(row.riskScore) }}</span>
            <el-tag
              v-if="isHighRisk(row.riskScore)"
              class="risk-tag"
              type="danger"
              effect="dark"
              size="small"
            >
              高风险
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Token（输入/输出）" width="170" align="center">
          <template #default="{ row }">
            {{ row.promptTokens ?? 0 }} / {{ row.completionTokens ?? 0 }}
          </template>
        </el-table-column>
        <el-table-column label="费用（元）" width="120" align="center">
          <template #default="{ row }">{{ formatCost(row.cost) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条评阅记录</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadReviews"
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

.trigger-card,
.data-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.trigger-card {
  margin-bottom: 18px;
}

.trigger-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.trigger-text {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 6px;
  color: #64748b;
  font-size: 13px;
}

.trigger-text strong {
  color: #0f172a;
  font-size: 15px;
}

.trigger-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 0 0 auto;
}

.submission-input {
  width: 240px;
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
}

.status-select {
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
  .trigger-row,
  .toolbar,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .trigger-actions,
  .submission-input,
  .status-select {
    width: 100%;
  }
}
</style>
