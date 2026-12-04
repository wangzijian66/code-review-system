<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchAssignments } from '@/api/assignment'
import { fetchGrades, publishGrade } from '@/api/grade'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const assignmentId = ref(null)
const assignmentOptions = ref([])
const publishingId = ref(null)

function formatScore(value) {
  if (value === null || value === undefined) return '-'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

async function loadAssignmentOptions() {
  try {
    const response = await fetchAssignments({ page: 1, size: 100 })
    assignmentOptions.value = response.data?.records || []
  } catch (error) {
    assignmentOptions.value = []
  }
}

async function loadGrades() {
  loading.value = true
  try {
    const response = await fetchGrades({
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
    ElMessage.error(error.message || '加载成绩列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadGrades()
}

function handleReset() {
  assignmentId.value = null
  current.value = 1
  loadGrades()
}

function handleSizeChange() {
  current.value = 1
  loadGrades()
}

async function handlePublish(row) {
  try {
    await ElMessageBox.confirm(
      `确认发布学生「${row.studentName || row.studentNo || ''}」的成绩？发布后学生即可查看。`,
      '发布成绩',
      { type: 'warning', confirmButtonText: '确认发布', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  publishingId.value = row.id
  try {
    await publishGrade(row.id)
    ElMessage.success('成绩已发布')
    await loadGrades()
  } catch (error) {
    ElMessage.error(error.message || '发布成绩失败')
  } finally {
    publishingId.value = null
  }
}

function viewDetail(row) {
  if (!row.submissionId) {
    ElMessage.warning('该成绩尚未关联提交，无法查看复核详情')
    return
  }
  router.push(`/teacher/reviews/${row.submissionId}`)
}

onMounted(() => {
  loadAssignmentOptions()
  loadGrades()
})
</script>

<template>
  <section class="grades-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 08 · GRADES</p>
        <h1>成绩管理</h1>
        <p class="subtitle">查看复核后的最终成绩，确认无误后发布给学生。</p>
      </div>
      <el-button :loading="loading" @click="loadGrades">刷新</el-button>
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
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <span class="page-total">共 {{ total }} 条成绩</span>
      </div>

      <el-table v-loading="loading" :data="records" border empty-text="暂无成绩记录">
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="assignmentTitle" label="作业" min-width="200" show-overflow-tooltip />
        <el-table-column label="提交次数" width="100" align="center">
          <template #default="{ row }">{{ row.attemptCount ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="功能分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.functionalScore) }}</template>
        </el-table-column>
        <el-table-column label="AI 分" width="100" align="center">
          <template #default="{ row }">{{ formatScore(row.aiScore) }}</template>
        </el-table-column>
        <el-table-column label="最终分" width="100" align="center">
          <template #default="{ row }">
            <strong class="final-score">{{ formatScore(row.score) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="发布状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.published ? 'success' : 'info'" effect="light">
              {{ row.published ? '已发布' : '未发布' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishedAt" label="发布时间" min-width="170">
          <template #default="{ row }">{{ row.publishedAt || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewDetail(row)">查看详情</el-button>
            <el-button
              v-if="!row.published"
              link
              type="success"
              :loading="publishingId === row.id"
              @click="handlePublish(row)"
            >
              发布
            </el-button>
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
          @current-change="loadGrades"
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

.final-score {
  color: #2563eb;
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

@media (max-width: 900px) {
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