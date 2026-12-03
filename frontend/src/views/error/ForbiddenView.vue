<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const target = computed(() => (userStore.isLoggedIn ? userStore.homePath : '/login'))

function goBack() {
  router.replace(target.value)
}
</script>

<template>
  <div class="error-page">
    <div class="error-code">403</div>
    <h1>无权限访问</h1>
    <p>当前账号角色与该页面不匹配，请使用对应角色的账号登录。</p>
    <el-button type="primary" size="large" @click="goBack">返回我的首页</el-button>
  </div>
</template>

<style scoped>
.error-page {
  display: flex;
  min-height: 100vh;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px;
  background:
    radial-gradient(circle at 50% 20%, rgba(37, 99, 235, 0.12), transparent 32%),
    #f8fbff;
  text-align: center;
}

.error-code {
  color: #bfdbfe;
  font-size: clamp(100px, 18vw, 180px);
  font-weight: 900;
  line-height: 1;
  letter-spacing: -0.08em;
}

h1 {
  margin: 4px 0 10px;
  color: #0f172a;
  font-size: 32px;
}

p {
  margin: 0 0 26px;
  color: #64748b;
  font-size: 14px;
}
</style>
