<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const user = computed(() => userStore.user || {})
</script>

<template>
  <section class="assignments-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow">STUDENT WORKSPACE</p>
        <h1>我的作业</h1>
        <p class="subtitle">
          {{ user.realName || user.username }}，欢迎进入学生端。
          <template v-if="user.clazzName">当前班级：{{ user.clazzName }}。</template>
        </p>
      </div>
      <el-tag type="success" effect="plain" size="large">JWT 已认证</el-tag>
    </div>

    <el-card shadow="never" class="placeholder-card">
      <div class="placeholder-mark">P0</div>
      <h2>作业列表将在步骤 5 接入</h2>
      <p>
        本步骤只完成登录认证、角色路由与页面框架，不提前实现课程、作业与提交业务。
      </p>
      <div class="identity-row">
        <span>账号：{{ user.username }}</span>
        <span>角色：{{ user.roleName || '学生' }}</span>
        <span>班级：{{ user.clazzName || '未绑定' }}</span>
      </div>
    </el-card>
  </section>
</template>

<style scoped>
.eyebrow {
  margin: 0 0 10px;
  color: #0f9f7f;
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

.placeholder-card {
  overflow: hidden;
  border-color: #d8e8e3;
  border-radius: 18px;
  text-align: center;
}

.placeholder-card :deep(.el-card__body) {
  padding: 56px 28px;
}

.placeholder-mark {
  display: grid;
  width: 72px;
  height: 72px;
  margin: 0 auto 20px;
  place-items: center;
  border-radius: 20px;
  background: rgba(15, 159, 127, 0.1);
  color: #0f9f7f;
  font-size: 18px;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.placeholder-card h2 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
}

.placeholder-card p {
  max-width: 620px;
  margin: 12px auto 24px;
  color: #64748b;
  font-size: 14px;
  line-height: 1.8;
}

.identity-row {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}

.identity-row span {
  padding: 8px 12px;
  border-radius: 999px;
  background: #f2faf8;
  color: #477267;
  font-size: 12px;
}

@media (max-width: 820px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
