<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  roleLabel: {
    type: String,
    required: true
  },
  menuItems: {
    type: Array,
    default: () => []
  },
  accent: {
    type: String,
    default: 'teacher'
  }
})

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activePath = computed(() => route.path)
const displayName = computed(
  () => userStore.user?.realName || userStore.user?.username || '当前用户'
)
const roleName = computed(
  () => userStore.user?.roleName || (userStore.roleCode === 'TEACHER' ? '教师' : '学生')
)
const classText = computed(() => userStore.user?.clazzName || '')
const roleDigits = computed(() => (userStore.roleCode === 'TEACHER' ? 'T' : 'S'))

function handleLogout() {
  userStore.clearSession()
  router.replace('/login')
}
</script>

<template>
  <div class="role-shell" :class="`role-shell--${props.accent}`">
    <aside class="role-aside">
      <div class="sidebar-brand">
        <div class="brand-mark">PY</div>
        <div>
          <strong>Python 评阅系统</strong>
          <small>{{ props.roleLabel }}</small>
        </div>
      </div>

      <div class="menu-caption">功能菜单</div>
      <el-menu
        :default-active="activePath"
        class="role-menu"
        background-color="transparent"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        router
      >
        <el-menu-item
          v-for="item in props.menuItems"
          :key="item.path || item.label"
          :index="item.path || item.label"
          :disabled="item.disabled"
        >
          <span class="menu-dot" />
          <span class="menu-label">{{ item.label }}</span>
          <small v-if="item.hint" class="menu-hint">{{ item.hint }}</small>
        </el-menu-item>
      </el-menu>
    </aside>

    <div class="role-body">
      <header class="role-header">
        <div class="header-context">
          <span class="context-eyebrow">{{ props.roleLabel }}</span>
          <strong>{{ route.meta.title || '工作台' }}</strong>
        </div>

        <div class="user-area">
          <span class="role-avatar">{{ roleDigits }}</span>
          <div class="user-copy">
            <strong>{{ displayName }}</strong>
            <small>
              {{ roleName }}
              <template v-if="classText"> · {{ classText }}</template>
            </small>
          </div>
          <el-button text class="logout-button" @click="handleLogout">退出登录</el-button>
        </div>
      </header>

      <main class="role-main">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.role-shell {
  --accent: #2563eb;
  --accent-soft: rgba(37, 99, 235, 0.1);
  display: flex;
  min-height: 100vh;
  background: #f5f8fc;
}

.role-shell--teacher {
  --accent: #2563eb;
  --accent-soft: rgba(37, 99, 235, 0.1);
}

.role-shell--student {
  --accent: #0f9f7f;
  --accent-soft: rgba(15, 159, 127, 0.12);
}

.role-aside {
  position: sticky;
  top: 0;
  display: flex;
  width: 248px;
  min-height: 100vh;
  flex-direction: column;
  align-self: flex-start;
  padding: 24px 16px;
  background: linear-gradient(180deg, #0f172a 0%, #172554 100%);
  color: #e2e8f0;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px 26px;
}

.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 13px;
  background: var(--accent);
  color: #ffffff;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.sidebar-brand strong,
.sidebar-brand small {
  display: block;
}

.sidebar-brand strong {
  color: #ffffff;
  font-size: 14px;
}

.sidebar-brand small {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
}

.menu-caption {
  padding: 0 12px 8px;
  color: #64748b;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.16em;
}

.role-menu {
  border-right: 0;
}

.role-menu :deep(.el-menu-item) {
  height: 46px;
  margin: 4px 0;
  border-radius: 10px;
  font-size: 14px;
}

.role-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.role-menu :deep(.el-menu-item.is-active) {
  background: var(--accent);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.16);
}

.role-menu :deep(.el-menu-item.is-disabled) {
  opacity: 0.42;
}

.menu-dot {
  width: 7px;
  height: 7px;
  flex: 0 0 auto;
  margin-right: 10px;
  border-radius: 999px;
  background: currentColor;
}

.menu-label {
  flex: 1;
}

.menu-hint {
  margin-left: 6px;
  color: #64748b;
  font-size: 10px;
}

.role-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.role-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 18px 32px;
  border-bottom: 1px solid #e2e8f0;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
}

.context-eyebrow {
  display: block;
  margin-bottom: 3px;
  color: #94a3b8;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.14em;
}

.header-context strong {
  color: #0f172a;
  font-size: 18px;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
}

.role-avatar {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 10px;
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 13px;
  font-weight: 800;
}

.user-copy strong,
.user-copy small {
  display: block;
}

.user-copy strong {
  color: #1e293b;
  font-size: 13px;
}

.user-copy small {
  margin-top: 2px;
  color: #94a3b8;
  font-size: 11px;
}

.logout-button {
  margin-left: 8px;
  color: #64748b;
}

.role-main {
  width: min(1180px, 100%);
  margin: 0 auto;
  padding: 34px 32px 64px;
}

@media (max-width: 860px) {
  .role-aside {
    width: 190px;
    padding: 18px 10px;
  }

  .sidebar-brand {
    padding-bottom: 18px;
  }

  .sidebar-brand strong {
    font-size: 13px;
  }

  .role-header {
    align-items: flex-start;
    padding: 16px 20px;
  }

  .user-copy {
    display: none;
  }

  .role-main {
    padding: 24px 20px 48px;
  }
}
</style>
