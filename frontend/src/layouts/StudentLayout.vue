<script setup>
import RoleLayout from '@/layouts/RoleLayout.vue'

const menuItems = [
  { path: '/student/dashboard', label: '首页' },
  { path: '/student/assignments', label: '我的作业' },
  { path: '/student/submissions', label: '我的提交' },
  { path: '/student/grades', label: '我的成绩' }
]
</script>

<template>
  <RoleLayout role-label="学生端" accent="student" :menu-items="menuItems">
    <RouterView />
  </RoleLayout>
</template>
