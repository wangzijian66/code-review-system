<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const errorMessage = ref('')

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demoAccounts = [
  { label: '教师演示账号', username: 'teacher01', password: '123456' },
  { label: '学生演示账号', username: 'student01', password: '123456' }
]

const redirectPath = computed(() => {
  const redirect = route.query.redirect
  return typeof redirect === 'string' ? redirect : ''
})

function fillAccount(account) {
  form.username = account.username
  form.password = account.password
  errorMessage.value = ''
}

function resolveTarget(user) {
  const prefix = user.roleCode === 'TEACHER' ? '/teacher' : '/student'
  if (redirectPath.value.startsWith(prefix)) {
    return redirectPath.value
  }
  return userStore.homePath
}

async function handleLogin() {
  errorMessage.value = ''
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  try {
    const user = await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    ElMessage.success(`欢迎回来，${user.realName || user.username}`)
    await router.replace(resolveTarget(user))
  } catch (error) {
    errorMessage.value = error.message || '登录失败，请检查用户名和密码'
  }
}
</script>

<template>
  <div class="login-page">
    <section class="brand-panel">
      <div class="brand-top">
        <div class="brand-mark">PY</div>
        <span>Python Review System</span>
      </div>

      <div class="brand-copy">
        <p class="eyebrow">GRADUATION PROJECT · P0</p>
        <h1>高校 Python 编程作业<br />智能评阅系统</h1>
        <p class="brand-description">
          面向 Python 基础课程的作业提交、Docker 自动判题、AI 辅助评阅与教师复核平台。
        </p>
      </div>

      <div class="brand-features">
        <div class="feature-item">
          <strong>01</strong>
          <span>JWT 身份认证与角色隔离</span>
        </div>
        <div class="feature-item">
          <strong>02</strong>
          <span>教师端 / 学生端独立工作台</span>
        </div>
        <div class="feature-item">
          <strong>03</strong>
          <span>刷新页面自动恢复登录态</span>
        </div>
      </div>
    </section>

    <section class="form-panel">
      <div class="login-card">
        <div class="card-heading">
          <p class="eyebrow">SIGN IN</p>
          <h2>账号登录</h2>
          <p>使用教师或学生账号进入对应工作台。</p>
        </div>

        <el-alert
          v-if="errorMessage"
          :title="errorMessage"
          type="error"
          :closable="false"
          show-icon
          class="login-alert"
        />

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="请输入用户名"
              autocomplete="username"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-button
            type="primary"
            size="large"
            native-type="submit"
            class="login-button"
            :loading="userStore.loginLoading"
          >
            登录系统
          </el-button>
        </el-form>

        <div class="demo-section">
          <div class="demo-title">演示账号 · 密码均为 123456</div>
          <div class="demo-actions">
            <button
              v-for="account in demoAccounts"
              :key="account.username"
              type="button"
              class="demo-button"
              @click="fillAccount(account)"
            >
              <strong>{{ account.label }}</strong>
              <span>{{ account.username }}</span>
            </button>
          </div>
        </div>
      </div>

      <p class="login-footer">本科毕业设计 · Spring Boot + Vue</p>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  grid-template-columns: minmax(0, 1.05fr) minmax(420px, 0.95fr);
  background: #f8fbff;
}

.brand-panel {
  position: relative;
  display: flex;
  min-height: 100vh;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
  padding: 46px clamp(36px, 6vw, 92px);
  background:
    radial-gradient(circle at 82% 20%, rgba(56, 189, 248, 0.25), transparent 28%),
    radial-gradient(circle at 12% 82%, rgba(37, 99, 235, 0.4), transparent 30%),
    linear-gradient(145deg, #0f172a 0%, #172554 52%, #1d4ed8 100%);
  color: #ffffff;
}

.brand-panel::after {
  position: absolute;
  right: -90px;
  bottom: 80px;
  width: 260px;
  height: 260px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
  content: '';
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #bfdbfe;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.13em;
  text-transform: uppercase;
}

.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border-radius: 13px;
  background: #ffffff;
  color: #1d4ed8;
  font-size: 13px;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.brand-copy {
  position: relative;
  z-index: 1;
  max-width: 620px;
  margin: 48px 0;
}

.eyebrow {
  margin: 0 0 14px;
  color: #60a5fa;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.2em;
}

.brand-copy .eyebrow {
  color: #93c5fd;
}

.brand-copy h1 {
  margin: 0;
  font-size: clamp(36px, 4.8vw, 64px);
  font-weight: 800;
  line-height: 1.14;
  letter-spacing: -0.035em;
}

.brand-description {
  max-width: 520px;
  margin: 24px 0 0;
  color: #cbd5e1;
  font-size: 15px;
  line-height: 1.9;
}

.brand-features {
  display: grid;
  max-width: 610px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.feature-item {
  padding: 16px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(6px);
}

.feature-item strong,
.feature-item span {
  display: block;
}

.feature-item strong {
  color: #93c5fd;
  font-size: 12px;
  letter-spacing: 0.12em;
}

.feature-item span {
  margin-top: 7px;
  color: #e2e8f0;
  font-size: 12px;
  line-height: 1.5;
}

.form-panel {
  display: flex;
  min-height: 100vh;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px clamp(24px, 5vw, 72px);
}

.login-card {
  width: min(430px, 100%);
  padding: 10px;
}

.card-heading h2 {
  margin: 0;
  color: #0f172a;
  font-size: 34px;
  letter-spacing: -0.025em;
}

.card-heading > p:last-child {
  margin: 10px 0 28px;
  color: #64748b;
  font-size: 14px;
}

.login-alert {
  margin-bottom: 18px;
}

.login-button {
  width: 100%;
  margin-top: 4px;
  border-radius: 10px;
  font-weight: 700;
  letter-spacing: 0.03em;
}

.demo-section {
  margin-top: 30px;
  padding-top: 22px;
  border-top: 1px solid #e2e8f0;
}

.demo-title {
  margin-bottom: 12px;
  color: #94a3b8;
  font-size: 12px;
}

.demo-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.demo-button {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 12px 14px;
  border: 1px solid #dbe5f2;
  border-radius: 10px;
  background: #f8fbff;
  color: #1e293b;
  cursor: pointer;
  text-align: left;
  transition: border-color 0.2s ease, background 0.2s ease;
}

.demo-button:hover {
  border-color: #93c5fd;
  background: #eff6ff;
}

.demo-button strong {
  font-size: 12px;
}

.demo-button span {
  margin-top: 3px;
  color: #64748b;
  font-family: Consolas, monospace;
  font-size: 12px;
}

.login-footer {
  margin: 28px 0 0;
  color: #94a3b8;
  font-size: 12px;
}

@media (max-width: 960px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    min-height: auto;
    padding: 32px 28px 38px;
  }

  .brand-copy {
    margin: 46px 0 34px;
  }

  .brand-copy h1 {
    font-size: clamp(33px, 8vw, 48px);
  }

  .form-panel {
    min-height: auto;
    padding: 44px 24px 56px;
  }
}

@media (max-width: 560px) {
  .brand-features,
  .demo-actions {
    grid-template-columns: 1fr;
  }
}
</style>
