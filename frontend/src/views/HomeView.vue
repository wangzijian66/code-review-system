<script setup>
import { computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useHealthStore } from '@/stores/health'

const healthStore = useHealthStore()
const { body, status, loading, error, checkedAt } = storeToRefs(healthStore)

const tagType = computed(() => {
  if (loading.value) {
    return 'info'
  }
  return status.value === 'UP' ? 'success' : 'danger'
})

const statusText = computed(() => {
  if (loading.value) {
    return '检测中'
  }
  return status.value
})

const responseText = computed(() => (body.value ? JSON.stringify(body.value, null, 2) : ''))

onMounted(() => {
  healthStore.check()
})
</script>

<template>
  <section class="home">
    <div class="welcome">
      <p class="eyebrow">STEP 1 · ENGINEERING SKELETON</p>
      <h1>前后端骨架已就绪</h1>
      <p>本页通过 Vite 代理请求 Spring Boot 健康检查接口，用于验证前后端通信。</p>
    </div>

    <el-card class="health-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="card-heading">
            <span class="card-title">后端健康检查</span>
            <code>GET /api/v1/health</code>
          </div>
          <el-button :loading="loading" @click="healthStore.check">重新检测</el-button>
        </div>
      </template>

      <div class="status-row">
        <span class="label">后端服务</span>
        <el-tag :type="tagType" size="large" effect="dark">{{ statusText }}</el-tag>
      </div>

      <el-alert
        v-if="error"
        :title="error"
        type="error"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else-if="status === 'UP'"
        title="前后端通信正常，Vite 代理工作正常"
        type="success"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else
        title="正在等待后端响应"
        type="info"
        :closable="false"
        show-icon
      />

      <div v-if="responseText" class="response-block">
        <div class="response-title">响应数据</div>
        <pre>{{ responseText }}</pre>
      </div>

      <p v-if="checkedAt" class="checked-at">最近检测：{{ checkedAt }}</p>
    </el-card>
  </section>
</template>

<style scoped>
.home {
  width: min(960px, 100%);
  margin: 0 auto;
  padding: 56px 24px 72px;
}

.welcome {
  margin-bottom: 28px;
}

.eyebrow {
  margin: 0 0 12px;
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.16em;
}

h1 {
  margin: 0 0 12px;
  color: #0f172a;
  font-size: clamp(30px, 5vw, 46px);
  line-height: 1.15;
}

.welcome > p:last-child {
  margin: 0;
  color: #64748b;
  font-size: 16px;
}

.health-card {
  border-radius: 18px;
  border-color: #e2e8f0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.card-heading {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.card-title {
  color: #0f172a;
  font-size: 18px;
  font-weight: 700;
}

code {
  color: #64748b;
  font-size: 13px;
}

.status-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin: 4px 0 20px;
}

.label {
  color: #475569;
  font-size: 15px;
}

.response-block {
  margin-top: 20px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #0f172a;
}

.response-title {
  padding: 10px 16px;
  border-bottom: 1px solid #1e293b;
  color: #94a3b8;
  font-size: 12px;
  letter-spacing: 0.08em;
}

pre {
  margin: 0;
  padding: 18px;
  overflow-x: auto;
  color: #dbeafe;
  font-family: 'Cascadia Code', Consolas, monospace;
  font-size: 13px;
  line-height: 1.7;
}

.checked-at {
  margin: 16px 0 0;
  color: #94a3b8;
  font-size: 12px;
}
</style>
