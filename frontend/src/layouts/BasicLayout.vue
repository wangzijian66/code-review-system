<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="brand">
        <span class="brand-mark">PY</span>
        <div>
          <strong>Python 作业智能评阅系统</strong>
          <small>高校 Python 编程课程 · 智能评阅</small>
        </div>
      </div>

      <div class="header-actions">
        <nav class="app-nav">
          <RouterLink to="/">健康检查</RouterLink>
          <RouterLink to="/demo/assignments">作业分页验证</RouterLink>
        </nav>
        <el-tag type="info" effect="plain">步骤 2 · 数据库与演示数据</el-tag>
      </div>
    </header>

    <main class="app-main">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.header-actions,
.app-nav {
  display: flex;
  align-items: center;
  gap: 14px;
}

.app-nav a {
  color: #64748b;
  font-size: 14px;
  text-decoration: none;
  transition: color 0.2s ease;
}

.app-nav a:hover,
.app-nav a.router-link-active {
  color: #2563eb;
}

@media (max-width: 720px) {
  .header-actions {
    align-items: flex-end;
    flex-direction: column-reverse;
    gap: 8px;
  }

  .app-nav {
    gap: 10px;
  }

  .app-nav a {
    font-size: 13px;
  }
}
</style>
