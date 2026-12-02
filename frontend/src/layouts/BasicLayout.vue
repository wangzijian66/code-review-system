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
      <el-tag type="info" effect="plain">步骤 1 · 工程骨架</el-tag>
    </header>

    <main class="app-main">
      <RouterView />
    </main>
  </div>
</template>
