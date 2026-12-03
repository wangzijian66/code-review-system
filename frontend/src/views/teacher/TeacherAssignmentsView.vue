<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  batchPublishAssignments,
  deleteAssignment,
  fetchAssignments,
  publishAssignment
} from '@/api/assignment'
import { fetchCourses } from '@/api/course'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')
const courseId = ref(null)
const status = ref('')
const courses = ref([])
const selectedRows = ref([])
const publishing = ref(false)

const statusOptions = [
  { value: 'DRAFT', label: '草稿' },
  { value: 'PUBLISHED', label: '已发布' },
  { value: 'CLOSED', label: '已关闭' }
]

const selectedDraftIds = computed(() =>
  selectedRows.value.filter((row) => row.status === 'DRAFT').map((row) => row.id)
)

function statusLabel(value) {
  if (value === 'DRAFT') return '草稿'
  if (value === 'PUBLISHED') return '已发布'
  if (value === 'CLOSED') return '已关闭'
  return value || '-'
}

function statusType(value) {
  if (value === 'PUBLISHED') return 'success'
  if (value === 'CLOSED') return 'warning'
  return 'info'
}

function formatScore(value) {
  const number = Number(value ?? 0)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

function isDeadlinePassed(deadline) {
  if (!deadline) return false
  return new Date(deadline.replace(' ', 'T')) <= new Date()
}

async function loadCourses() {
  try {
    const response = await fetchCourses({ page: 1, size: 100 })
    courses.value = response.data?.records || []
  } catch (error) {
    courses.value = []
    ElMessage.error(error.message || '加载课程列表失败')
  }
}

async function loadAssignments() {
  loading.value = true
  try {
    const response = await fetchAssignments({
      page: current.value,
      size: size.value,
      keyword: keyword.value || undefined,
      courseId: courseId.value || undefined,
      status: status.value || undefined
    })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载作业列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadAssignments()
}

function handleReset() {
  keyword.value = ''
  courseId.value = null
  status.value = ''
  current.value = 1
  loadAssignments()
}

function handleSizeChange() {
  current.value = 1
  loadAssignments()
}

function handleSelectionChange(rows) {
  selectedRows.value = rows
}

function isDraftRow(row) {
  return row.status === 'DRAFT'
}

function goCreate() {
  router.push('/teacher/assignments/edit')
}

function goEdit(row) {
  router.push(`/teacher/assignments/edit/${row.id}`)
}

async function handlePublish(row) {
  try {
    await ElMessageBox.confirm(
      `确定发布作业“${row.title}”吗？发布后学生即可看到该作业。`,
      '发布确认',
      { type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消' }
    )
    await publishAssignment(row.id)
    ElMessage.success('作业已发布')
    await loadAssignments()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '发布作业失败')
    }
  }
}

async function handleBatchPublish() {
  if (selectedDraftIds.value.length === 0) {
    ElMessage.warning('请先勾选草稿状态的作业')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定批量发布选中的 ${selectedDraftIds.value.length} 份草稿作业吗？`,
      '批量发布确认',
      { type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消' }
    )
    publishing.value = true
    const response = await batchPublishAssignments(selectedDraftIds.value)
    const result = response.data || {}
    if ((result.failCount || 0) === 0) {
      ElMessage.success(`已成功发布 ${result.successCount || 0} 份作业`)
    } else {
      ElMessage.warning(
        `发布成功 ${result.successCount || 0} 份，失败 ${result.failCount || 0} 份：${(result.errors || []).join('；')}`
      )
    }
    selectedRows.value = []
    await loadAssignments()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '批量发布失败')
    }
  } finally {
    publishing.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除草稿作业“${row.title}”吗？删除后不可恢复。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteAssignment(row.id)
    ElMessage.success('作业已删除')
    if (records.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    await loadAssignments()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除作业失败')
    }
  }
}

onMounted(() => {
  loadCourses()
  loadAssignments()
})
</script>

<template>
  <section class="assignments-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 05 · ASSIGNMENT</p>
        <h1>作业管理</h1>
        <p class="subtitle">配置作业、评分点与测试用例，发布后对应班级学生即可查看。</p>
      </div>
      <el-button type="primary" size="large" @click="goCreate">新建作业</el-button>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <div class="filter-row">
          <el-input
            v-model="keyword"
            class="keyword-input"
            clearable
            placeholder="按作业标题搜索"
            @keyup.enter="handleSearch"
          />
          <el-select v-model="courseId" class="course-select" clearable placeholder="全部课程">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="`${course.code} · ${course.name}`"
              :value="course.id"
            />
          </el-select>
          <el-select v-model="status" class="status-select" clearable placeholder="全部状态">
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="toolbar-actions">
          <el-button
            type="success"
            plain
            :loading="publishing"
            :disabled="selectedDraftIds.length === 0"
            @click="handleBatchPublish"
          >
            批量发布{{ selectedDraftIds.length ? `（${selectedDraftIds.length}）` : '' }}
          </el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="records"
        row-key="id"
        border
        empty-text="暂无作业"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" :selectable="isDraftRow" />
        <el-table-column prop="title" label="作业标题" min-width="200">
          <template #default="{ row }">
            <button class="title-link" type="button" @click="goEdit(row)">{{ row.title }}</button>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="clazzName" label="班级" min-width="140" show-overflow-tooltip />
        <el-table-column label="截止时间" width="190">
          <template #default="{ row }">
            <span>{{ row.deadline || '-' }}</span>
            <el-tag v-if="isDeadlinePassed(row.deadline)" type="warning" size="small" class="deadline-tag">
              已截止
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总分" width="90" align="center">
          <template #default="{ row }">{{ formatScore(row.totalScore) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submissionCount" label="提交数" width="90" align="center" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goEdit(row)">编辑</el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              link
              type="success"
              @click="handlePublish(row)"
            >
              发布
            </el-button>
            <el-button
              link
              type="danger"
              :disabled="row.status !== 'DRAFT'"
              :title="row.status !== 'DRAFT' ? '仅草稿作业可以删除' : ''"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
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
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.keyword-input {
  width: 220px;
}

.course-select {
  width: 210px;
}

.status-select {
  width: 140px;
}

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #1d4ed8;
  font: inherit;
  font-weight: 600;
  text-align: left;
  cursor: pointer;
}

.title-link:hover {
  text-decoration: underline;
}

.deadline-tag {
  margin-left: 8px;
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

  .keyword-input,
  .course-select,
  .status-select {
    width: 100%;
  }

  .filter-row {
    width: 100%;
  }
}
</style>
