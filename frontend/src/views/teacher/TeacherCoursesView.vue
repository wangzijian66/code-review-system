<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  bindCourseClasses,
  createCourse,
  deleteCourse,
  fetchCourseClasses,
  fetchCourses,
  unbindCourseClass,
  updateCourse
} from '@/api/course'
import { fetchClasses } from '@/api/clazz'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')

const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  code: '',
  name: '',
  description: '',
  status: 'ACTIVE'
})

const statusOptions = [
  { value: 'ACTIVE', label: '启用' },
  { value: 'ARCHIVED', label: '归档' }
]

const rules = {
  code: [
    { required: true, message: '请输入课程编码', trigger: 'blur' },
    { min: 2, max: 32, message: '长度应为 2~32 位', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]+$/,
      message: '只能包含字母、数字、下划线和短横线',
      trigger: 'blur'
    }
  ],
  name: [
    { required: true, message: '请输入课程名称', trigger: 'blur' },
    { min: 2, max: 100, message: '长度应为 2~100 位', trigger: 'blur' }
  ],
  status: [{ required: true, message: '请选择课程状态', trigger: 'change' }]
}

const bindDialog = reactive({
  visible: false,
  loading: false,
  saving: false,
  course: null,
  classes: [],
  selectedIds: []
})

function statusLabel(status) {
  return status === 'ARCHIVED' ? '归档' : '启用'
}

function statusType(status) {
  return status === 'ARCHIVED' ? 'info' : 'success'
}

async function loadCourses() {
  loading.value = true
  try {
    const response = await fetchCourses({
      page: current.value,
      size: size.value,
      keyword: keyword.value || undefined
    })
    const data = response.data || {}
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
  } catch (error) {
    records.value = []
    ElMessage.error(error.message || '加载课程失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadCourses()
}

function handleReset() {
  keyword.value = ''
  current.value = 1
  loadCourses()
}

function handleSizeChange() {
  current.value = 1
  loadCourses()
}

function resetForm() {
  Object.assign(form, {
    id: null,
    code: '',
    name: '',
    description: '',
    status: 'ACTIVE'
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  dialogMode.value = 'create'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: row.id,
    code: row.code,
    name: row.name,
    description: row.description || '',
    status: row.status || 'ACTIVE'
  })
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  const payload = {
    code: form.code.trim(),
    name: form.name.trim(),
    description: form.description?.trim() || null,
    status: form.status
  }
  try {
    if (dialogMode.value === 'create') {
      await createCourse(payload)
      ElMessage.success('课程创建成功')
    } else {
      await updateCourse(form.id, payload)
      ElMessage.success('课程更新成功')
    }
    dialogVisible.value = false
    await loadCourses()
  } catch (error) {
    ElMessage.error(error.message || '保存课程失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除课程“${row.name}”吗？存在班级绑定或作业时不允许删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteCourse(row.id)
    ElMessage.success('课程已删除')
    if (records.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    await loadCourses()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除课程失败')
    }
  }
}

async function openBindDialog(row) {
  bindDialog.visible = true
  bindDialog.loading = true
  bindDialog.course = row
  bindDialog.classes = []
  bindDialog.selectedIds = []
  try {
    const [boundResponse, allResponse] = await Promise.all([
      fetchCourseClasses(row.id),
      fetchClasses({ page: 1, size: 100 })
    ])
    bindDialog.classes = allResponse.data?.records || []
    bindDialog.selectedIds = (boundResponse.data || []).map((item) => item.id)
  } catch (error) {
    ElMessage.error(error.message || '加载班级失败')
  } finally {
    bindDialog.loading = false
  }
}

async function saveBindings() {
  bindDialog.saving = true
  try {
    const [boundResponse] = await Promise.all([fetchCourseClasses(bindDialog.course.id)])
    const originalIds = new Set((boundResponse.data || []).map((item) => item.id))
    const targetIds = new Set(bindDialog.selectedIds)
    const toAdd = [...targetIds].filter((id) => !originalIds.has(id))
    const toRemove = [...originalIds].filter((id) => !targetIds.has(id))

    for (const classId of toRemove) {
      await unbindCourseClass(bindDialog.course.id, classId)
    }
    if (toAdd.length > 0) {
      await bindCourseClasses(bindDialog.course.id, toAdd)
    }
    ElMessage.success('班级绑定已更新')
    bindDialog.visible = false
    await loadCourses()
  } catch (error) {
    ElMessage.error(error.message || '保存班级绑定失败')
  } finally {
    bindDialog.saving = false
  }
}

onMounted(loadCourses)
</script>

<template>
  <section class="course-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">TEACHER · COURSES</p>
        <h1>课程管理</h1>
        <p class="subtitle">维护本人课程，绑定授课班级，课程编码全局唯一。</p>
      </div>
      <el-button type="primary" @click="openCreate">新增课程</el-button>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="按课程编码或名称搜索"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <div class="toolbar-actions">
          <el-button @click="handleSearch">搜索</el-button>
          <el-button text @click="handleReset">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="records" row-key="id" stripe border empty-text="暂无课程">
        <el-table-column prop="code" label="课程编码" width="130" />
        <el-table-column prop="name" label="课程名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="classCount" label="绑定班级" width="90" align="center" />
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openBindDialog(row)">绑定班级</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 条课程</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadCourses"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增课程' : '编辑课程'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="课程编码" prop="code">
          <el-input v-model="form.code" maxlength="32" placeholder="如 PY101" />
        </el-form-item>
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="如 Python 程序设计" />
        </el-form-item>
        <el-form-item label="课程描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="1000"
            show-word-limit
            placeholder="选填，最多 1000 字"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio v-for="item in statusOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bindDialog.visible" title="绑定班级" width="520px" destroy-on-close>
      <div v-loading="bindDialog.loading">
        <p class="dialog-tip">
          课程：{{ bindDialog.course?.name }}。仅可绑定本人负责的班级，重复绑定会自动忽略。
        </p>
        <el-select
          v-model="bindDialog.selectedIds"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          placeholder="请选择班级"
          class="full-width"
        >
          <el-option
            v-for="item in bindDialog.classes"
            :key="item.id"
            :label="`${item.code} · ${item.name}（${item.studentCount} 人）`"
            :value="item.id"
          />
        </el-select>
        <el-empty v-if="!bindDialog.loading && bindDialog.classes.length === 0" description="暂无可用班级，请先创建班级" />
      </div>
      <template #footer>
        <el-button @click="bindDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="bindDialog.saving" @click="saveBindings">保存绑定</el-button>
      </template>
    </el-dialog>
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

.search-input {
  max-width: 340px;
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

.dialog-tip {
  margin: 0 0 14px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.7;
}

.full-width {
  width: 100%;
}

@media (max-width: 760px) {
  .page-heading,
  .toolbar,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .search-input {
    max-width: none;
    width: 100%;
  }
}
</style>
