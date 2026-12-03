<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const target = computed(() => (userStore.isLoggedIn ? userStore.homePath : '/login'))
</script>

<template>
  <div class="error-page">
    <div class="error-code">404</div>
    <h1>页面不存在</h1>
    <p>你访问的地址不存在或已经被移动。</p>
    <el-button type="primary" size="large" @click="router.replace(target)">返回首页</el-button>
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
    radial-gradient(circle at 50% 20%, rgba(15, 159, 127, 0.12), transparent 32%),
    #f8fbff;
  text-align: center;
}

.error-code {
  color: #d1fae5;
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
