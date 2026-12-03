<script setup>
import RoleLayout from '@/layouts/RoleLayout.vue'

const menuItems = [
  { path: '/student/assignments', label: '我的作业', hint: '步骤 5' },
  { path: '/student/submissions', label: '我的提交', disabled: true, hint: '步骤 6' },
  { path: '/student/grades', label: '我的成绩', disabled: true, hint: '步骤 8' }
]
</script>

<template>
  <RoleLayout role-label="学生端" accent="student" :menu-items="menuItems">
    <RouterView />
  </RoleLayout>
</template>

