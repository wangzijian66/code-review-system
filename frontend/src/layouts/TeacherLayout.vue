<script setup>
import RoleLayout from '@/layouts/RoleLayout.vue'

const menuItems = [
  { path: '/teacher/dashboard', label: '首页', hint: '工作台' },
  { path: '/teacher/courses', label: '课程管理', hint: '步骤 4' },
  { path: '/teacher/classes', label: '班级管理', hint: '步骤 4' },
  { path: '/teacher/assignments', label: '作业管理', hint: '步骤 5' },
  { path: '/teacher/ai-reviews', label: 'AI 评阅', hint: '步骤 7' },
  { path: '/teacher/reviews', label: '复核队列', disabled: true, hint: '步骤 8' },
  { path: '/teacher/grades', label: '成绩管理', disabled: true, hint: '步骤 8' }
]
</script>

<template>
  <RoleLayout role-label="教师端" accent="teacher" :menu-items="menuItems">
    <RouterView />
  </RoleLayout>
</template>


