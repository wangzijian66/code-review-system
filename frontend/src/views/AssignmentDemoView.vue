<script setup>
import { onMounted, ref } from 'vue'
import { fetchDemoAssignments } from '@/api/demo'

const records = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const pages = ref(0)
const loading = ref(false)
const error = ref('')

const statusText = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  CLOSED: '已截止'
}

const statusType = {
  DRAFT: 'info',
  PUBLISHED: 'success',
  CLOSED: 'warning'
}

async function loadData() {
  loading.value = true
  error.value = ''
  try {
    const response = await fetchDemoAssignments({
      page: current.value,
      size: size.value
    })
    if (response.code !== 0) {
      throw new Error(response.message || '接口返回失败')
    }
    const data = response.data
    records.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
    size.value = data.size || 10
    pages.value = data.pages || 0
  } catch (exception) {
    records.value = []
    error.value = exception.message || '加载作业分页数据失败'
  } finally {
    loading.value = false
  }
}

async function handlePageChange() {
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <section class="demo-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STEP 2 · DATABASE &amp; DEMO DATA</p>
        <h1>作业分页数据验证</h1>
        <p class="subtitle">
          通过 Element Plus 表格与分页组件验证后端
          <code>GET /api/v1/demo/assignments</code> 返回的分页结构。
        </p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData">刷新数据</el-button>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
      show-icon
      class="page-alert"
    />

    <el-card class="data-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">作业列表</span>
            <span class="card-subtitle">数据来自 MySQL 演示数据</span>
          </div>
          <div class="page-meta">
            <el-tag effect="plain">records: {{ records.length }}</el-tag>
            <el-tag effect="plain">total: {{ total }}</el-tag>
            <el-tag effect="plain">current: {{ current }}</el-tag>
            <el-tag effect="plain">size: {{ size }}</el-tag>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="records"
        row-key="id"
        stripe
        border
        empty-text="暂无作业数据"
      >
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="title" label="作业标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="clazzName" label="班级" min-width="140" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType[row.status] || 'info'" effect="plain">
              {{ statusText[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="90" align="right" />
        <el-table-column prop="submissionCount" label="提交数" width="90" align="center" />
        <el-table-column prop="deadline" label="截止时间" width="180" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
      </el-table>

      <div class="pagination-row">
        <span class="pagination-tip">共 {{ pages }} 页，可翻页验证分页接口</span>
        <el-pagination
          v-model:current-page="current"
          v-model:page-size="size"
          :page-sizes="[5, 10, 20]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          background
          @change="handlePageChange"
        />
      </div>
    </el-card>
  </section>
</template>

<style scoped>
.demo-page {
  width: min(1320px, 100%);
  margin: 0 auto;
  padding: 48px 24px 72px;
}

.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
}

.eyebrow {
  margin: 0 0 12px;
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.16em;
}

h1 {
  margin: 0 0 10px;
  color: #0f172a;
  font-size: clamp(28px, 4vw, 40px);
  line-height: 1.15;
}

.subtitle {
  margin: 0;
  color: #64748b;
  font-size: 15px;
}

code {
  padding: 2px 6px;
  border-radius: 6px;
  background: #e2e8f0;
  color: #1e293b;
  font-size: 13px;
}

.page-alert {
  margin-bottom: 18px;
}

.data-card {
  border-radius: 18px;
  border-color: #e2e8f0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.card-title {
  color: #0f172a;
  font-size: 18px;
  font-weight: 700;
}

.card-subtitle {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 13px;
}

.page-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 22px;
}

.pagination-tip {
  color: #94a3b8;
  font-size: 13px;
}

@media (max-width: 900px) {
  .page-heading,
  .card-header,
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .pagination-row {
    overflow-x: auto;
  }
}
</style>
