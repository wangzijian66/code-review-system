<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AiAssignmentSuggester from '@/components/AiAssignmentSuggester.vue'
import {
  createAssignment,
  fetchAssignment,
  fetchRubrics,
  fetchTestCases,
  publishAssignment,
  saveRubrics,
  saveTestCases,
  updateAssignment
} from '@/api/assignment'
import { fetchCourseClasses, fetchCourses } from '@/api/course'

const route = useRoute()
const router = useRouter()

const assignmentId = computed(() => (route.params.id ? Number(route.params.id) : null))
const isEdit = computed(() => Boolean(assignmentId.value))

const loading = ref(false)
const saving = ref(false)
const activeTab = ref('basic')
const loaded = ref(false)
const dirty = ref(false)
const allowLeave = ref(false)
const formRef = ref()
const aiVisible = ref(false)

const courses = ref([])
const classes = ref([])
const classLoading = ref(false)

const form = reactive({
  courseId: null,
  clazzId: null,
  title: '',
  description: '',
  deadline: '',
  totalScore: 100
})

const rubrics = ref([])
const testCases = ref([])

const rubricSum = computed(() => roundScore(
  rubrics.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0)
))
const testCaseSum = computed(() => roundScore(
  testCases.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0)
))
const rubricDiff = computed(() => roundScore(Number(form.totalScore || 0) - rubricSum.value))
const rubricMatched = computed(() => Math.abs(rubricDiff.value) <= 0.01)
const aiAvailable = computed(() => (
  (form.description?.trim().length || 0) >= 20 && Number(form.totalScore) > 0
))

const typeOptions = [
  { value: 'FUNCTION', label: 'FUNCTION · 功能实现' },
  { value: 'AI', label: 'AI · AI 评阅' },
  { value: 'MANUAL', label: 'MANUAL · 人工评分' }
]

const rules = {
  courseId: [{ required: true, message: '请选择所属课程', trigger: 'change' }],
  clazzId: [{ required: true, message: '请选择目标班级', trigger: 'change' }],
  title: [
    { required: true, message: '请输入作业标题', trigger: 'blur' },
    { min: 2, max: 200, message: '标题长度应为 2~200 位', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请填写题目描述', trigger: 'blur' },
    { max: 10000, message: '题目描述不能超过 10000 字', trigger: 'blur' }
  ],
  deadline: [{ required: true, validator: validateDeadline, trigger: 'change' }],
  totalScore: [
    { required: true, message: '请填写作业总分', trigger: 'change' },
    {
      validator: (rule, value, callback) => {
        if (!(Number(value) > 0)) {
          callback(new Error('作业总分必须大于 0'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ]
}

function validateDeadline(rule, value, callback) {
  if (!value) {
    callback(new Error('请选择截止时间'))
    return
  }
  if (new Date(value.replace(' ', 'T')) <= new Date()) {
    callback(new Error('截止时间必须晚于当前时间'))
    return
  }
  callback()
}

function roundScore(value) {
  return Math.round((Number(value) || 0) * 100) / 100
}

function formatScore(value) {
  const number = Number(value ?? 0)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

function formatDateTime(date) {
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function defaultDeadline() {
  const date = new Date()
  date.setDate(date.getDate() + 7)
  date.setHours(23, 59, 59, 0)
  return formatDateTime(date)
}

function createRubric(overrides = {}) {
  return {
    id: null,
    name: '',
    description: '',
    type: 'FUNCTION',
    score: 0,
    weight: 1.0,
    sortOrder: rubrics.value.length + 1,
    ...overrides
  }
}

function createTestCase(overrides = {}) {
  return {
    id: null,
    name: '',
    inputData: '',
    expectedOutput: '',
    score: 0,
    hidden: false,
    sortOrder: testCases.value.length + 1,
    ...overrides
  }
}

function typeLabel(value) {
  return typeOptions.find((item) => item.value === value)?.label || value || '-'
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

async function loadClasses(courseId, selectedId = null) {
  classes.value = []
  if (!courseId) {
    return
  }
  classLoading.value = true
  try {
    const response = await fetchCourseClasses(courseId)
    classes.value = response.data || []
    if (selectedId && classes.value.some((item) => item.id === selectedId)) {
      form.clazzId = selectedId
    }
  } catch (error) {
    ElMessage.error(error.message || '加载课程班级失败')
  } finally {
    classLoading.value = false
  }
}

async function loadPage() {
  loading.value = true
  try {
    await loadCourses()
    if (isEdit.value) {
      const [detailResponse, rubricResponse, testCaseResponse] = await Promise.all([
        fetchAssignment(assignmentId.value),
        fetchRubrics(assignmentId.value),
        fetchTestCases(assignmentId.value)
      ])
      const detail = detailResponse.data || {}
      Object.assign(form, {
        courseId: detail.courseId,
        clazzId: detail.clazzId,
        title: detail.title || '',
        description: detail.description || '',
        deadline: detail.deadline || '',
        totalScore: Number(detail.totalScore ?? 100)
      })
      rubrics.value = (rubricResponse.data || []).map((item) => ({
        id: item.id,
        name: item.name || '',
        description: item.description || '',
        type: item.type || 'FUNCTION',
        score: Number(item.score ?? 0),
        weight: 1.0,
        sortOrder: item.sortOrder ?? 1
      }))
      testCases.value = (testCaseResponse.data || []).map((item) => ({
        id: item.id,
        name: item.name || '',
        inputData: item.inputData ?? '',
        expectedOutput: item.expectedOutput ?? '',
        score: Number(item.score ?? 0),
        hidden: Boolean(item.hidden),
        sortOrder: item.sortOrder ?? 1
      }))
      await loadClasses(detail.courseId, detail.clazzId)
    } else {
      form.deadline = defaultDeadline()
      rubrics.value = [
        createRubric({
          name: '功能实现',
          description: '测试用例通过情况',
          type: 'FUNCTION',
          score: 80,
          weight: 1.0,
          sortOrder: 1
        }),
        createRubric({
          name: '代码规范',
          description: '命名、结构与可读性',
          type: 'MANUAL',
          score: 20,
          weight: 1.0,
          sortOrder: 2
        })
      ]
      testCases.value = [
        createTestCase({
          name: '用例1-正常输入',
          inputData: '',
          expectedOutput: '',
          score: 20,
          hidden: false,
          sortOrder: 1
        })
      ]
    }
  } catch (error) {
    ElMessage.error(error.message || '加载作业失败')
    allowLeave.value = true
    await router.replace('/teacher/assignments')
  } finally {
    await nextTick()
    loaded.value = true
    dirty.value = false
    loading.value = false
  }
}

async function handleCourseChange(courseId) {
  form.clazzId = null
  classes.value = []
  if (courseId) {
    await loadClasses(courseId)
  }
}

watch(
  () => form.courseId,
  (value, oldValue) => {
    if (!loaded.value || value === oldValue) {
      return
    }
    handleCourseChange(value)
  }
)

watch(
  [form, rubrics, testCases],
  () => {
    if (loaded.value && !allowLeave.value) {
      dirty.value = true
    }
  },
  { deep: true }
)

function addRubric() {
  rubrics.value.push(createRubric())
}

function removeRubric(index) {
  rubrics.value.splice(index, 1)
  reindexRubrics()
}

function moveRubric(index, offset) {
  moveRow(rubrics.value, index, offset)
  reindexRubrics()
}

function reindexRubrics() {
  rubrics.value.forEach((item, index) => {
    item.sortOrder = index + 1
  })
}

function addTestCase() {
  testCases.value.push(createTestCase())
}

function removeTestCase(index) {
  testCases.value.splice(index, 1)
  reindexTestCases()
}

function moveTestCase(index, offset) {
  moveRow(testCases.value, index, offset)
  reindexTestCases()
}

function reindexTestCases() {
  testCases.value.forEach((item, index) => {
    item.sortOrder = index + 1
  })
}

function moveRow(list, index, offset) {
  const target = index + offset
  if (target < 0 || target >= list.length) {
    return
  }
  const current = list[index]
  list[index] = list[target]
  list[target] = current
}

function validateRubrics() {
  for (let index = 0; index < rubrics.value.length; index += 1) {
    const item = rubrics.value[index]
    if (!item.name?.trim()) {
      return `第 ${index + 1} 个评分点名称不能为空`
    }
    if (!item.type) {
      return `第 ${index + 1} 个评分点类型不能为空`
    }
    if (!(Number(item.score) > 0)) {
      return `第 ${index + 1} 个评分点分值必须大于 0`
    }
    if (!item.sortOrder || item.sortOrder < 1) {
      return `第 ${index + 1} 个评分点排序必须从 1 开始`
    }
  }
  if (!rubricMatched.value) {
    const diff = Math.abs(rubricDiff.value)
    return rubricDiff.value > 0
      ? `评分点合计 ${formatScore(rubricSum.value)} 分，比作业总分 ${formatScore(form.totalScore)} 分少 ${formatScore(diff)} 分，请调整后再保存`
      : `评分点合计 ${formatScore(rubricSum.value)} 分，比作业总分 ${formatScore(form.totalScore)} 分多 ${formatScore(diff)} 分，请调整后再保存`
  }
  return null
}

function validateTestCases() {
  if (testCases.value.length === 0) {
    return '至少需要 1 条测试用例'
  }
  for (let index = 0; index < testCases.value.length; index += 1) {
    const item = testCases.value[index]
    if (!item.name?.trim()) {
      return `第 ${index + 1} 条测试用例名称不能为空`
    }
    if (item.expectedOutput === null || item.expectedOutput === undefined) {
      return `第 ${index + 1} 条测试用例的期望输出不能为空`
    }
    if (!(Number(item.score) > 0)) {
      return `第 ${index + 1} 条测试用例分值必须大于 0`
    }
    if (!item.sortOrder || item.sortOrder < 1) {
      return `第 ${index + 1} 条测试用例排序必须从 1 开始`
    }
  }
  if (testCaseSum.value > Number(form.totalScore)) {
    return '测试用例分值合计不能超过作业总分'
  }
  return null
}

function buildBasicPayload() {
  return {
    courseId: form.courseId,
    clazzId: form.clazzId,
    title: form.title.trim(),
    description: form.description?.trim() || null,
    deadline: form.deadline,
    totalScore: Number(form.totalScore)
  }
}

function buildRubricPayload() {
  return rubrics.value.map((item, index) => ({
    id: item.id || null,
    name: item.name.trim(),
    description: item.description?.trim() || null,
    type: item.type,
    score: Number(item.score),
    weight: 1.0,
    sortOrder: index + 1
  }))
}

function buildTestCasePayload() {
  return testCases.value.map((item, index) => ({
    id: item.id || null,
    name: item.name.trim(),
    inputData: item.inputData ?? '',
    expectedOutput: item.expectedOutput ?? '',
    score: Number(item.score),
    hidden: Boolean(item.hidden),
    sortOrder: index + 1
  }))
}

async function persistAll() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    activeTab.value = 'basic'
    ElMessage.warning('请先完善基本信息')
    return null
  }

  const rubricError = validateRubrics()
  if (rubricError) {
    activeTab.value = 'rubrics'
    ElMessage.warning(rubricError)
    return null
  }

  const testCaseError = validateTestCases()
  if (testCaseError) {
    activeTab.value = 'testCases'
    ElMessage.warning(testCaseError)
    return null
  }

  saving.value = true
  try {
    const payload = buildBasicPayload()
    let savedId = assignmentId.value
    if (isEdit.value) {
      await updateAssignment(savedId, payload)
    } else {
      const response = await createAssignment(payload)
      savedId = response.data.id
      allowLeave.value = true
      await router.replace(`/teacher/assignments/edit/${savedId}`)
      allowLeave.value = false
    }
    await saveRubrics(savedId, buildRubricPayload())
    await saveTestCases(savedId, buildTestCasePayload())
    dirty.value = false
    return savedId
  } catch (error) {
    ElMessage.error(error.message || '保存作业失败')
    return null
  } finally {
    saving.value = false
    allowLeave.value = false
  }
}

async function handleSave(publish) {
  if (publish && rubrics.value.length === 0) {
    activeTab.value = 'rubrics'
    ElMessage.warning('发布前至少需要配置 1 个评分点')
    return
  }
  const savedId = await persistAll()
  if (!savedId) {
    return
  }
  if (!publish) {
    ElMessage.success('作业草稿已保存')
    return
  }

  saving.value = true
  try {
    await publishAssignment(savedId)
    dirty.value = false
    allowLeave.value = true
    ElMessage.success('作业已保存并发布')
    await router.push('/teacher/assignments')
  } catch (error) {
    ElMessage.error(error.message || '发布作业失败，请检查评分点和测试用例')
  } finally {
    saving.value = false
    allowLeave.value = false
  }
}

function handleAiApply(payload) {
  rubrics.value = payload.rubrics.map((item) => createRubric(item))
  testCases.value = payload.testCases.map((item) => createTestCase(item))
  reindexRubrics()
  reindexTestCases()
  activeTab.value = 'rubrics'
  dirty.value = true
  ElMessage.success('AI 建议已应用到表单，确认无误后请手动保存')
}

function goBack() {
  router.push('/teacher/assignments')
}

function handleBeforeUnload(event) {
  if (!dirty.value || allowLeave.value) {
    return
  }
  event.preventDefault()
  event.returnValue = ''
}

onBeforeRouteLeave(async () => {
  if (!dirty.value || allowLeave.value) {
    return true
  }
  try {
    await ElMessageBox.confirm(
      '当前作业有未保存的修改，确定离开吗？',
      '离开确认',
      { type: 'warning', confirmButtonText: '离开', cancelButtonText: '继续编辑' }
    )
    return true
  } catch (error) {
    return false
  }
})

onMounted(() => {
  window.addEventListener('beforeunload', handleBeforeUnload)
  loadPage()
})

onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', handleBeforeUnload)
})
</script>

<template>
  <section v-loading="loading" class="edit-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 05 · ASSIGNMENT EDITOR</p>
        <h1>{{ isEdit ? '编辑作业' : '新建作业' }}</h1>
        <p class="subtitle">
          先保存基本信息，再配置评分点与测试用例，最后发布给目标班级。
        </p>
      </div>
      <div class="heading-actions">
        <el-tooltip
          :disabled="aiAvailable"
          content="请先填写至少 20 字的题目描述和有效的作业总分"
          placement="bottom"
        >
          <span>
            <el-button type="primary" plain :disabled="!aiAvailable" @click="aiVisible = true">
              AI 辅助生成
            </el-button>
          </span>
        </el-tooltip>
        <el-button @click="goBack">返回列表</el-button>
      </div>
    </div>

    <el-card shadow="never" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px" :disabled="loading">
        <div class="form-grid">
          <el-form-item label="作业标题" prop="title" class="field-wide">
            <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="如：循环与条件判断练习" />
          </el-form-item>

          <el-form-item label="所属课程" prop="courseId">
            <el-select
              v-model="form.courseId"
              class="full-width"
              filterable
              placeholder="请选择本人课程"
            >
              <el-option
                v-for="course in courses"
                :key="course.id"
                :label="`${course.code} · ${course.name}`"
                :value="course.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="目标班级" prop="clazzId">
            <el-select
              v-model="form.clazzId"
              class="full-width"
              filterable
              :loading="classLoading"
              :disabled="!form.courseId"
              placeholder="请选择该课程已绑定班级"
            >
              <el-option
                v-for="clazz in classes"
                :key="clazz.id"
                :label="`${clazz.code} · ${clazz.name}（${clazz.studentCount} 人）`"
                :value="clazz.id"
              />
            </el-select>
            <p v-if="form.courseId && !classLoading && classes.length === 0" class="field-tip">
              该课程尚未绑定班级，请先到课程管理中绑定。
            </p>
          </el-form-item>

          <el-form-item label="截止时间" prop="deadline">
            <el-date-picker
              v-model="form.deadline"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              format="YYYY-MM-DD HH:mm:ss"
              placeholder="请选择截止时间"
              class="full-width"
            />
          </el-form-item>

          <el-form-item label="作业总分" prop="totalScore">
            <el-input-number
              v-model="form.totalScore"
              class="full-width"
              :min="0.01"
              :max="9999"
              :precision="2"
              :step="1"
              controls-position="right"
            />
          </el-form-item>

          <el-form-item label="题目描述" prop="description" class="field-wide">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="5"
              maxlength="10000"
              show-word-limit
              placeholder="描述题目要求、输入输出格式与提交说明"
            />
          </el-form-item>
        </div>
      </el-form>

      <el-tabs v-model="activeTab" class="config-tabs">
        <el-tab-pane :label="`评分点（${rubrics.length}）`" name="rubrics">
          <div
            class="sum-bar"
            :class="{ 'sum-bar--over': !rubricMatched }"
          >
            <span>评分点合计：<strong>{{ formatScore(rubricSum) }}</strong> / 总分 {{ formatScore(form.totalScore) }}</span>
            <span v-if="!rubricMatched" class="sum-diff">差额 {{ formatScore(Math.abs(rubricDiff)) }} 分</span>
            <span v-else class="sum-ok">合计与总分一致</span>
          </div>

          <el-table :data="rubrics" border empty-text="暂无评分点">
            <el-table-column label="名称" min-width="150">
              <template #default="{ row }">
                <el-input v-model="row.name" maxlength="100" placeholder="评分点名称" />
              </template>
            </el-table-column>
            <el-table-column label="类型" width="190">
              <template #default="{ row }">
                <el-select v-model="row.type">
                  <el-option
                    v-for="item in typeOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="分值" width="120">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.score"
                  :min="0"
                  :max="9999"
                  :precision="2"
                  :step="1"
                  controls-position="right"
                  class="full-width"
                />
              </template>
            </el-table-column>
            <el-table-column label="说明" min-width="190">
              <template #default="{ row }">
                <el-input v-model="row.description" maxlength="500" placeholder="评分说明（选填）" />
              </template>
            </el-table-column>
            <el-table-column label="排序" width="100">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.sortOrder"
                  :min="1"
                  :max="99"
                  :precision="0"
                  controls-position="right"
                  class="full-width"
                />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ $index }">
                <el-button link type="primary" :disabled="$index === 0" @click="moveRubric($index, -1)">
                  上移
                </el-button>
                <el-button link type="primary" :disabled="$index === rubrics.length - 1" @click="moveRubric($index, 1)">
                  下移
                </el-button>
                <el-button link type="danger" @click="removeRubric($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-button class="add-row-button" plain type="primary" @click="addRubric">新增评分点</el-button>
        </el-tab-pane>

        <el-tab-pane :label="`测试用例（${testCases.length}）`" name="testCases">
          <div
            class="sum-bar"
            :class="{ 'sum-bar--over': testCaseSum > Number(form.totalScore) }"
          >
            <span>功能分合计：<strong>{{ formatScore(testCaseSum) }}</strong> / 总分 {{ formatScore(form.totalScore) }}</span>
            <span>隐藏用例仅教师可见，学生详情只展示公开用例。</span>
          </div>

          <el-table :data="testCases" border empty-text="暂无测试用例">
            <el-table-column label="名称" min-width="150">
              <template #default="{ row }">
                <el-input v-model="row.name" maxlength="100" placeholder="用例名称" />
              </template>
            </el-table-column>
            <el-table-column label="输入" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.inputData" type="textarea" :rows="2" placeholder="stdin 输入（可为空）" />
              </template>
            </el-table-column>
            <el-table-column label="期望输出" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.expectedOutput" type="textarea" :rows="2" placeholder="stdout 期望输出" />
              </template>
            </el-table-column>
            <el-table-column label="分值" width="120">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.score"
                  :min="0"
                  :max="9999"
                  :precision="2"
                  :step="1"
                  controls-position="right"
                  class="full-width"
                />
              </template>
            </el-table-column>
            <el-table-column label="隐藏" width="90" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.hidden" />
              </template>
            </el-table-column>
            <el-table-column label="排序" width="100">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.sortOrder"
                  :min="1"
                  :max="99"
                  :precision="0"
                  controls-position="right"
                  class="full-width"
                />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ $index }">
                <el-button link type="primary" :disabled="$index === 0" @click="moveTestCase($index, -1)">
                  上移
                </el-button>
                <el-button link type="primary" :disabled="$index === testCases.length - 1" @click="moveTestCase($index, 1)">
                  下移
                </el-button>
                <el-button link type="danger" @click="removeTestCase($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-button class="add-row-button" plain type="primary" @click="addTestCase">新增测试用例</el-button>
        </el-tab-pane>
      </el-tabs>

      <div class="action-bar">
        <div class="action-hint">
          {{ isEdit ? '保存后立即生效；已发布作业请谨慎修改。' : '新建作业默认为草稿，发布后学生可见。' }}
        </div>
        <div class="action-buttons">
          <el-button @click="goBack">返回列表</el-button>
          <el-button :loading="saving" :disabled="!rubricMatched" @click="handleSave(false)">保存草稿</el-button>
          <el-button type="primary" :loading="saving" :disabled="!rubricMatched" @click="handleSave(true)">保存并发布</el-button>
        </div>
      </div>
    </el-card>

    <AiAssignmentSuggester
      v-model="aiVisible"
      :title="form.title"
      :description="form.description"
      :total-score="Number(form.totalScore)"
      language="python"
      @apply="handleAiApply"
    />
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

.heading-actions {
  display: flex;
  gap: 8px;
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

.form-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 24px;
}

.field-wide {
  grid-column: 1 / -1;
}

.full-width {
  width: 100%;
}

.field-tip {
  margin: 6px 0 0;
  color: #f59e0b;
  font-size: 12px;
  line-height: 1.5;
}

.config-tabs {
  margin-top: 8px;
}

.sum-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
  padding: 12px 16px;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  background: #eff6ff;
  color: #334155;
  font-size: 13px;
}

.sum-bar strong {
  color: #1d4ed8;
  font-size: 16px;
}

.sum-bar--over {
  border-color: #fecaca;
  background: #fef2f2;
}

.sum-bar--over strong {
  color: #dc2626;
}

.sum-diff {
  color: #dc2626;
  font-weight: 700;
}

.sum-ok {
  color: #15803d;
}

.add-row-button {
  margin-top: 14px;
}

.action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px solid #e2e8f0;
}

.action-hint {
  color: #94a3b8;
  font-size: 12px;
}

.action-buttons {
  display: flex;
  gap: 8px;
}

@media (max-width: 860px) {
  .page-heading,
  .action-bar {
    align-items: flex-start;
    flex-direction: column;
  }

  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .action-buttons {
    width: 100%;
    flex-wrap: wrap;
  }
}
</style>
