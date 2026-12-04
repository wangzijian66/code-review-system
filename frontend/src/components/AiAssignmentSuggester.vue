<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { aiSuggestAssignment } from '@/api/assignment'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  description: { type: String, default: '' },
  totalScore: { type: Number, default: 100 },
  language: { type: String, default: 'python' }
})

const emit = defineEmits(['update:modelValue', 'apply'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const generating = ref(false)
const generated = ref(false)
const rubrics = ref([])
const testCases = ref([])
const warnings = ref([])

const typeOptions = [
  { value: 'FUNCTION', label: 'FUNCTION · 功能实现' },
  { value: 'AI', label: 'AI · AI 评阅' },
  { value: 'MANUAL', label: 'MANUAL · 人工评分' }
]

const selectedRubrics = computed(() => rubrics.value.filter((item) => item.checked))
const selectedTestCases = computed(() => testCases.value.filter((item) => item.checked))
const selectedRubricSum = computed(() => roundScore(
  selectedRubrics.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0)
))
const selectedFunctionSum = computed(() => roundScore(
  selectedRubrics.value
    .filter((item) => item.type === 'FUNCTION')
    .reduce((sum, item) => sum + (Number(item.score) || 0), 0)
))
const selectedTestCaseSum = computed(() => roundScore(
  selectedTestCases.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0)
))
const hiddenCount = computed(() => selectedTestCases.value.filter((item) => item.hidden).length)
const rubricDiff = computed(() => roundScore(Number(props.totalScore || 0) - selectedRubricSum.value))
const rubricMatched = computed(() => Math.abs(rubricDiff.value) <= 0.01)

function roundScore(value) {
  return Math.round((Number(value) || 0) * 100) / 100
}

function formatScore(value) {
  const number = Number(value ?? 0)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) {
      generate()
    }
  }
)

async function generate() {
  const description = props.description?.trim() || ''
  if (description.length < 20) {
    ElMessage.warning('题目描述至少 20 字后才能使用 AI 辅助生成')
    return
  }
  if (!(Number(props.totalScore) > 0)) {
    ElMessage.warning('请先填写有效的作业总分')
    return
  }
  generating.value = true
  generated.value = false
  warnings.value = []
  try {
    const response = await aiSuggestAssignment({
      title: props.title?.trim() || '未命名作业',
      description,
      totalScore: Number(props.totalScore),
      language: props.language || 'python'
    })
    const data = response.data || {}
    rubrics.value = (data.rubrics || []).map((item, index) => ({
      checked: true,
      name: item.name || '',
      description: item.description || '',
      type: item.type || 'FUNCTION',
      score: Number(item.score ?? 0),
      sortOrder: index + 1
    }))
    testCases.value = (data.testCases || []).map((item, index) => ({
      checked: true,
      name: item.name || '',
      inputData: item.inputData ?? '',
      expectedOutput: item.expectedOutput ?? '',
      score: Number(item.score ?? 0),
      hidden: Boolean(item.hidden),
      sortOrder: index + 1
    }))
    warnings.value = data.warnings || []
    generated.value = true
  } catch (error) {
    generated.value = false
    ElMessage.error(error.message || 'AI 生成失败，请稍后重试')
  } finally {
    generating.value = false
  }
}

async function apply() {
  if (selectedRubrics.value.length === 0) {
    ElMessage.warning('请至少勾选 1 个评分点')
    return
  }
  const invalidRubric = selectedRubrics.value.find(
    (item) => !item.name?.trim() || !(Number(item.score) > 0)
  )
  if (invalidRubric) {
    ElMessage.warning('评分点名称不能为空且分值必须大于 0')
    return
  }
  if (!rubricMatched.value) {
    ElMessage.warning(
      `勾选的评分点合计 ${formatScore(selectedRubricSum.value)} 分，与作业总分相差 ${formatScore(Math.abs(rubricDiff.value))} 分，请调整后再应用`
    )
    return
  }
  if (selectedTestCases.value.length === 0) {
    ElMessage.warning('请至少勾选 1 条测试用例')
    return
  }
  const invalidCase = selectedTestCases.value.find(
    (item) => !item.name?.trim() || !(Number(item.score) > 0)
  )
  if (invalidCase) {
    ElMessage.warning('测试用例名称不能为空且分值必须大于 0')
    return
  }
  if (selectedTestCaseSum.value > selectedFunctionSum.value + 0.01) {
    ElMessage.warning('测试用例分值合计不能超过 FUNCTION 评分点合计')
    return
  }

  try {
    await ElMessageBox.confirm(
      '将使用 AI 草稿覆盖当前未保存的评分点和测试用例，是否继续？',
      '应用到表单',
      { type: 'warning', confirmButtonText: '应用', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }

  emit('apply', {
    rubrics: selectedRubrics.value.map((item, index) => ({
      name: item.name.trim(),
      description: item.description?.trim() || null,
      type: item.type,
      score: Number(item.score),
      weight: 1.0,
      sortOrder: index + 1
    })),
    testCases: selectedTestCases.value.map((item, index) => ({
      name: item.name.trim(),
      inputData: item.inputData ?? '',
      expectedOutput: item.expectedOutput ?? '',
      score: Number(item.score),
      hidden: Boolean(item.hidden),
      sortOrder: index + 1
    }))
  })
  visible.value = false
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="AI 辅助生成评分点与测试用例"
    width="min(1100px, 94vw)"
    top="6vh"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <div
      v-if="generating"
      v-loading="true"
      class="suggest-loading"
      element-loading-text="AI 正在生成草稿，可能需要 10~60 秒…"
    />

    <template v-else-if="generated">
      <el-alert v-if="warnings.length" type="warning" :closable="false" class="suggest-warnings">
        <template #title>AI 提示（请人工确认）</template>
        <ul class="warning-list">
          <li v-for="(item, index) in warnings" :key="index">{{ item }}</li>
        </ul>
      </el-alert>

      <div class="suggest-summary">
        <span>
          评分点合计：<strong>{{ formatScore(selectedRubricSum) }}</strong> / {{ formatScore(totalScore) }}
        </span>
        <span :class="rubricMatched ? 'sum-ok' : 'sum-bad'">
          {{ rubricMatched ? '合计一致' : `差额 ${formatScore(Math.abs(rubricDiff))} 分` }}
        </span>
        <span>
          用例合计：<strong>{{ formatScore(selectedTestCaseSum) }}</strong> / FUNCTION {{ formatScore(selectedFunctionSum) }}
        </span>
        <span :class="hiddenCount >= 2 ? 'sum-ok' : 'sum-bad'">隐藏用例 {{ hiddenCount }} 条</span>
      </div>

      <h3 class="suggest-title">评分点（勾选 {{ selectedRubrics.length }} / {{ rubrics.length }}）</h3>
      <el-table :data="rubrics" border size="small" max-height="260">
        <el-table-column label="选用" width="60" align="center">
          <template #default="{ row }">
            <el-checkbox v-model="row.checked" />
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="150">
          <template #default="{ row }">
            <el-input v-model="row.name" maxlength="100" />
          </template>
        </el-table-column>
        <el-table-column label="类型" width="180">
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
        <el-table-column label="说明" min-width="200">
          <template #default="{ row }">
            <el-input v-model="row.description" maxlength="500" />
          </template>
        </el-table-column>
      </el-table>

      <h3 class="suggest-title">测试用例（勾选 {{ selectedTestCases.length }} / {{ testCases.length }}）</h3>
      <el-table :data="testCases" border size="small" max-height="300">
        <el-table-column label="选用" width="60" align="center">
          <template #default="{ row }">
            <el-checkbox v-model="row.checked" />
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="150">
          <template #default="{ row }">
            <el-input v-model="row.name" maxlength="100" />
          </template>
        </el-table-column>
        <el-table-column label="输入" min-width="150">
          <template #default="{ row }">
            <el-input v-model="row.inputData" type="textarea" :rows="2" />
          </template>
        </el-table-column>
        <el-table-column label="期望输出" min-width="150">
          <template #default="{ row }">
            <el-input v-model="row.expectedOutput" type="textarea" :rows="2" />
          </template>
        </el-table-column>
        <el-table-column label="分值" width="110">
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
        <el-table-column label="隐藏" width="80" align="center">
          <template #default="{ row }">
            <el-switch v-model="row.hidden" />
          </template>
        </el-table-column>
      </el-table>
    </template>

    <el-empty v-else description="尚未生成草稿">
      <el-button type="primary" :loading="generating" @click="generate">开始生成</el-button>
    </el-empty>

    <template #footer>
      <span class="footer-tip">应用后只填充表单，仍需手动保存才会落库。</span>
      <el-button @click="visible = false">关闭</el-button>
      <el-button v-if="generated" :loading="generating" @click="generate">重新生成</el-button>
      <el-button v-if="generated" type="primary" @click="apply">应用到表单</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.suggest-loading {
  height: 320px;
}

.suggest-warnings {
  margin-bottom: 14px;
}

.warning-list {
  margin: 6px 0 0;
  padding-left: 18px;
  line-height: 1.7;
}

.suggest-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
  margin-bottom: 10px;
  padding: 10px 14px;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  background: #eff6ff;
  color: #334155;
  font-size: 13px;
}

.suggest-summary strong {
  color: #1d4ed8;
}

.sum-ok {
  color: #15803d;
  font-weight: 600;
}

.sum-bad {
  color: #dc2626;
  font-weight: 600;
}

.suggest-title {
  margin: 18px 0 8px;
  color: #0f172a;
  font-size: 15px;
}

.full-width {
  width: 100%;
}

.footer-tip {
  margin-right: 12px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
