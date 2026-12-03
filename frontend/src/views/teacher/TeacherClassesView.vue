<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addClassStudents,
  createClass,
  deleteClass,
  fetchClassStudents,
  fetchClasses,
  fetchStudents,
  removeClassStudent,
  updateClass
} from '@/api/clazz'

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
  grade: ''
})

const rules = {
  code: [
    { required: true, message: '请输入班级编码', trigger: 'blur' },
    { min: 2, max: 32, message: '长度应为 2~32 位', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入班级名称', trigger: 'blur' },
    { min: 2, max: 100, message: '长度应为 2~100 位', trigger: 'blur' }
  ],
  grade: [
    {
      validator: (rule, value, callback) => {
        if (!value || /^\d{4}$/.test(value)) {
          callback()
          return
        }
        callback(new Error('请输入 4 位年份，如 2023'))
      },
      trigger: 'blur'
    }
  ]
}

const drawer = reactive({
  visible: false,
  loading: false,
  clazz: null,
  records: [],
  total: 0,
  current: 1,
  size: 10,
  keyword: ''
})

const addDialog = reactive({
  visible: false,
  loading: false,
  saving: false,
  candidates: [],
  selectedIds: []
})

const drawerTitle = computed(() => {
  if (!drawer.clazz) {
    return '班级学生'
  }
  return `班级学生 · ${drawer.clazz.code} ${drawer.clazz.name}`
})

async function loadClasses() {
  loading.value = true
  try {
    const response = await fetchClasses({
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
    ElMessage.error(error.message || '加载班级失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  loadClasses()
}

function handleReset() {
  keyword.value = ''
  current.value = 1
  loadClasses()
}

function handleSizeChange() {
  current.value = 1
  loadClasses()
}

function resetForm() {
  Object.assign(form, { id: null, code: '', name: '', grade: '' })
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
    grade: row.grade || ''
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
    grade: form.grade?.trim() || null
  }
  try {
    if (dialogMode.value === 'create') {
      await createClass(payload)
      ElMessage.success('班级创建成功')
    } else {
      await updateClass(form.id, payload)
      ElMessage.success('班级更新成功')
    }
    dialogVisible.value = false
    await loadClasses()
  } catch (error) {
    ElMessage.error(error.message || '保存班级失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除班级“${row.name}”吗？存在学生或课程绑定时不允许删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteClass(row.id)
    ElMessage.success('班级已删除')
    if (records.value.length === 1 && current.value > 1) {
      current.value -= 1
    }
    await loadClasses()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除班级失败')
    }
  }
}

async function openStudentDrawer(row) {
  drawer.visible = true
  drawer.clazz = row
  drawer.current = 1
  drawer.keyword = ''
  await loadClassStudents()
}

async function loadClassStudents() {
  if (!drawer.clazz) {
    return
  }
  drawer.loading = true
  try {
    const response = await fetchClassStudents(drawer.clazz.id, {
      page: drawer.current,
      size: drawer.size,
      keyword: drawer.keyword || undefined
    })
    const data = response.data || {}
    drawer.records = data.records || []
    drawer.total = data.total || 0
    drawer.current = data.current || 1
    drawer.size = data.size || 10
  } catch (error) {
    drawer.records = []
    ElMessage.error(error.message || '加载班级学生失败')
  } finally {
    drawer.loading = false
  }
}

function searchStudents() {
  drawer.current = 1
  loadClassStudents()
}

function studentSizeChange() {
  drawer.current = 1
  loadClassStudents()
}

async function openAddStudents() {
  addDialog.visible = true
  addDialog.loading = true
  addDialog.selectedIds = []
  addDialog.candidates = []
  try {
    const response = await fetchStudents({ page: 1, size: 100 })
    addDialog.candidates = (response.data?.records || []).filter(
      (student) => student.clazzId !== drawer.clazz?.id
    )
    if (addDialog.candidates.length === 0) {
      ElMessage.info('暂无可添加的学生，当前教师名下学生均已在该班级')
    }
  } catch (error) {
    ElMessage.error(error.message || '加载学生失败')
  } finally {
    addDialog.loading = false
  }
}

async function submitAddStudents() {
  if (addDialog.selectedIds.length === 0) {
    ElMessage.warning('请至少选择一名学生')
    return
  }
  addDialog.saving = true
  try {
    await addClassStudents(drawer.clazz.id, addDialog.selectedIds)
    ElMessage.success('学生已加入班级')
    addDialog.visible = false
    await Promise.all([loadClassStudents(), loadClasses()])
    if (drawer.clazz) {
      const latest = records.value.find((item) => item.id === drawer.clazz.id)
      if (latest) {
        drawer.clazz = latest
      }
    }
  } catch (error) {
    ElMessage.error(error.message || '添加学生失败')
  } finally {
    addDialog.saving = false
  }
}

async function handleRemoveStudent(student) {
  try {
    await ElMessageBox.confirm(
      `确定将“${student.realName}”移出班级“${drawer.clazz.name}”吗？`,
      '移出确认',
      { type: 'warning', confirmButtonText: '移出', cancelButtonText: '取消' }
    )
    await removeClassStudent(drawer.clazz.id, student.id)
    ElMessage.success('学生已移出班级')
    if (drawer.records.length === 1 && drawer.current > 1) {
      drawer.current -= 1
    }
    await Promise.all([loadClassStudents(), loadClasses()])
    const latest = records.value.find((item) => item.id === drawer.clazz.id)
    if (latest) {
      drawer.clazz = latest
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '移出学生失败')
    }
  }
}

onMounted(loadClasses)
</script>

<template>
  <section class="class-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">TEACHER · CLASSES</p>
        <h1>班级管理</h1>
        <p class="subtitle">维护本人班级，添加或移出学生，一个学生同一时间只归属一个班级。</p>
      </div>
      <el-button type="primary" @click="openCreate">新增班级</el-button>
    </div>

    <el-card shadow="never" class="data-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="按班级编码或名称搜索"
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

      <el-table v-loading="loading" :data="records" row-key="id" stripe border empty-text="暂无班级">
        <el-table-column prop="code" label="班级编码" width="130" />
        <el-table-column prop="name" label="班级名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="grade" label="年级" width="90" align="center">
          <template #default="{ row }">{{ row.grade || '—' }}</template>
        </el-table-column>
        <el-table-column prop="studentCount" label="学生数" width="90" align="center" />
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openStudentDrawer(row)">学生管理</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ total }} 个班级</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @current-change="loadClasses"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增班级' : '编辑班级'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="班级编码" prop="code">
          <el-input v-model="form.code" maxlength="32" placeholder="如 CS2301" />
        </el-form-item>
        <el-form-item label="班级名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="如 计算机2301班" />
        </el-form-item>
        <el-form-item label="年级" prop="grade">
          <el-input v-model="form.grade" maxlength="4" placeholder="选填，如 2023" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer.visible" :title="drawerTitle" size="72%">
      <div class="drawer-toolbar">
        <el-input
          v-model="drawer.keyword"
          placeholder="按学号、姓名或用户名搜索"
          clearable
          class="search-input"
          @keyup.enter="searchStudents"
          @clear="searchStudents"
        />
        <div class="toolbar-actions">
          <el-button @click="searchStudents">搜索</el-button>
          <el-button type="primary" @click="openAddStudents">添加学生</el-button>
        </div>
      </div>

      <el-table v-loading="drawer.loading" :data="drawer.records" row-key="id" stripe border empty-text="班级暂无学生">
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="username" label="用户名" min-width="130" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'" effect="plain">
              {{ row.status === 'ENABLED' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleRemoveStudent(row)">移出</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <span class="page-total">共 {{ drawer.total }} 名学生</span>
        <el-pagination
          v-model:current-page="drawer.current"
          v-model:page-size="drawer.size"
          :page-sizes="[10, 20, 50]"
          :total="drawer.total"
          layout="sizes, prev, pager, next"
          background
          @current-change="loadClassStudents"
          @size-change="studentSizeChange"
        />
      </div>
    </el-drawer>

    <el-dialog v-model="addDialog.visible" title="添加学生" width="560px" destroy-on-close>
      <div v-loading="addDialog.loading">
        <p class="dialog-tip">
          仅显示本人班级或未分班的学生。若学生已在本人其他班级，添加后会从原班级调入当前班级。
        </p>
        <el-select
          v-model="addDialog.selectedIds"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          placeholder="请选择学生"
          class="full-width"
        >
          <el-option
            v-for="student in addDialog.candidates"
            :key="student.id"
            :label="`${student.studentNo || student.username} · ${student.realName}`"
            :value="student.id"
          >
            <span>{{ student.studentNo || student.username }} · {{ student.realName }}</span>
            <span class="option-hint">{{ student.clazzName || '未分班' }}</span>
          </el-option>
        </el-select>
      </div>
      <template #footer>
        <el-button @click="addDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="addDialog.saving" @click="submitAddStudents">添加</el-button>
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

.toolbar,
.drawer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
}

.drawer-toolbar {
  margin-bottom: 18px;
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

.option-hint {
  float: right;
  margin-left: 16px;
  color: #94a3b8;
  font-size: 12px;
}

@media (max-width: 760px) {
  .page-heading,
  .toolbar,
  .drawer-toolbar,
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

