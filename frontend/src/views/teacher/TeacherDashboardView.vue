<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const user = computed(() => userStore.user || {})
</script>

<template>
  <section class="dashboard-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">TEACHER WORKSPACE</p>
        <h1>教师工作台</h1>
        <p class="subtitle">
          {{ user.realName || user.username }}，欢迎进入教师端。登录认证与角色权限已生效。
        </p>
      </div>
      <el-tag type="success" effect="plain" size="large">JWT 已认证</el-tag>
    </div>

    <div class="status-grid">
      <el-card shadow="never" class="status-card">
        <div class="status-label">当前角色</div>
        <div class="status-value">{{ user.roleName || '教师' }}</div>
        <div class="status-note">角色编码 {{ user.roleCode }}</div>
      </el-card>

      <el-card shadow="never" class="status-card">
        <div class="status-label">登录账号</div>
        <div class="status-value">{{ user.username }}</div>
        <div class="status-note">刷新页面会通过 /auth/me 恢复登录态</div>
      </el-card>

      <el-card shadow="never" class="status-card">
        <div class="status-label">当前进度</div>
        <div class="status-value">步骤 4</div>
        <div class="status-note">课程与班级管理</div>
      </el-card>
    </div>

    <el-card shadow="never" class="next-card">
      <template #header>
        <div class="card-header">
          <strong>后续功能入口</strong>
          <el-tag effect="plain">按开发计划逐步开放</el-tag>
        </div>
      </template>
      <div class="next-list">
        <div class="next-item">
          <span>作业、评分点与测试用例</span>
          <small>步骤 5</small>
        </div>
        <div class="next-item">
          <span>提交判题与 Docker 判题</span>
          <small>步骤 6</small>
        </div>
        <div class="next-item">
          <span>AI 评阅、复核与成绩</span>
          <small>步骤 7 - 8</small>
        </div>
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
  margin-bottom: 24px;
}

h1 {
  margin: 0;
  color: #0f172a;
  font-size: clamp(30px, 4vw, 44px);
  letter-spacing: -0.03em;
}

.subtitle {
  margin: 10px 0 0;
  color: #64748b;
  font-size: 14px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.status-card {
  border-color: #e2e8f0;
  border-radius: 16px;
}

.status-label {
  color: #94a3b8;
  font-size: 12px;
}

.status-value {
  margin-top: 10px;
  color: #0f172a;
  font-size: 23px;
  font-weight: 800;
}

.status-note {
  margin-top: 8px;
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.5;
}

.next-card {
  margin-top: 20px;
  border-color: #e2e8f0;
  border-radius: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.next-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.next-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px;
  border: 1px dashed #dbe5f2;
  border-radius: 12px;
  background: #f8fbff;
  color: #334155;
  font-size: 13px;
}

.next-item small {
  color: #94a3b8;
  white-space: nowrap;
}

@media (max-width: 900px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .status-grid,
  .next-list {
    grid-template-columns: 1fr;
  }
}
</style>

