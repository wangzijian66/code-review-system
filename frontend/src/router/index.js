import { createRouter, createWebHistory } from 'vue-router'
import BlankLayout from '@/layouts/BlankLayout.vue'
import TeacherLayout from '@/layouts/TeacherLayout.vue'
import StudentLayout from '@/layouts/StudentLayout.vue'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'root',
      component: BlankLayout,
      meta: { title: '首页' }
    },
    {
      path: '/login',
      component: BlankLayout,
      children: [
        {
          path: '',
          name: 'login',
          component: () => import('@/views/login/LoginView.vue'),
          meta: { title: '登录' }
        }
      ]
    },
    {
      path: '/teacher',
      component: TeacherLayout,
      meta: { requiresAuth: true, roles: ['TEACHER'] },
      children: [
        {
          path: '',
          redirect: '/teacher/dashboard'
        },
        {
          path: 'dashboard',
          name: 'teacher-dashboard',
          component: () => import('@/views/teacher/TeacherDashboardView.vue'),
          meta: { title: '教师首页', roles: ['TEACHER'] }
        },
        {
          path: 'courses',
          name: 'teacher-courses',
          component: () => import('@/views/teacher/TeacherCoursesView.vue'),
          meta: { title: '课程管理', roles: ['TEACHER'] }
        },
        {
          path: 'classes',
          name: 'teacher-classes',
          component: () => import('@/views/teacher/TeacherClassesView.vue'),
          meta: { title: '班级管理', roles: ['TEACHER'] }
        },
        {
          path: 'assignments',
          name: 'TeacherAssignments',
          component: () => import('@/views/teacher/TeacherAssignmentsView.vue'),
          meta: { title: '作业管理', roles: ['TEACHER'] }
        },
        {
          path: 'assignments/edit/:id?',
          name: 'TeacherAssignmentEdit',
          component: () => import('@/views/teacher/TeacherAssignmentEditView.vue'),
          meta: { title: '作业编辑', roles: ['TEACHER'] }
        },
        {
          path: 'ai-reviews',
          name: 'TeacherAiReviews',
          component: () => import('@/views/teacher/TeacherAiReviewsView.vue'),
          meta: { title: 'AI 评阅', roles: ['TEACHER'] }
        },
        {
          path: 'ai-reviews/:submissionId',
          name: 'TeacherAiReviewDetail',
          component: () => import('@/views/teacher/TeacherAiReviewDetailView.vue'),
          meta: { title: 'AI 评阅详情', roles: ['TEACHER'] }
        },
        {
          path: 'reviews',
          name: 'TeacherReviews',
          component: () => import('@/views/teacher/TeacherReviewsView.vue'),
          meta: { title: '复核队列', roles: ['TEACHER'] }
        },
        {
          path: 'reviews/:submissionId',
          name: 'TeacherReviewDetail',
          component: () => import('@/views/teacher/TeacherReviewDetailView.vue'),
          meta: { title: '复核详情', roles: ['TEACHER'] }
        },
        {
          path: 'grades',
          name: 'TeacherGrades',
          component: () => import('@/views/teacher/TeacherGradesView.vue'),
          meta: { title: '成绩管理', roles: ['TEACHER'] }
        }
      ]
    },
    {
      path: '/student',
      component: StudentLayout,
      meta: { requiresAuth: true, roles: ['STUDENT'] },
      children: [
        {
          path: '',
          redirect: '/student/dashboard'
        },
        {
          path: 'dashboard',
          name: 'StudentDashboard',
          component: () => import('@/views/student/StudentDashboardView.vue'),
          meta: { title: '学生首页', roles: ['STUDENT'] }
        },
        {
          path: 'assignments',
          name: 'StudentAssignments',
          component: () => import('@/views/student/StudentAssignmentsView.vue'),
          meta: { title: '我的作业', roles: ['STUDENT'] }
        },
        {
          path: 'assignments/:id',
          name: 'StudentAssignmentDetail',
          component: () => import('@/views/student/StudentAssignmentDetailView.vue'),
          meta: { title: '作业详情', roles: ['STUDENT'] }
        },
        {
          path: 'submissions',
          name: 'StudentSubmissions',
          component: () => import('@/views/student/StudentSubmissionsView.vue'),
          meta: { title: '我的提交', roles: ['STUDENT'] }
        },
        {
          path: 'grades',
          name: 'StudentGrades',
          component: () => import('@/views/student/StudentGradesView.vue'),
          meta: { title: '我的成绩', roles: ['STUDENT'] }
        }
      ]
    },
    {
      path: '/403',
      component: BlankLayout,
      children: [
        {
          path: '',
          name: 'forbidden',
          component: () => import('@/views/error/ForbiddenView.vue'),
          meta: { title: '无权限' }
        }
      ]
    },
    {
      path: '/404',
      component: BlankLayout,
      children: [
        {
          path: '',
          name: 'not-found',
          component: () => import('@/views/error/NotFoundView.vue'),
          meta: { title: '页面不存在' }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/404'
    }
  ]
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()

  if (to.name === 'root') {
    if (!userStore.token) {
      return '/login'
    }
    if (!userStore.initialized) {
      await userStore.restoreSession()
    }
    return userStore.isLoggedIn ? userStore.homePath : '/login'
  }

  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  if (userStore.token && !userStore.initialized) {
    await userStore.restoreSession()
  }

  if (requiresAuth && !userStore.isLoggedIn) {
    return {
      name: 'login',
      query: { redirect: to.fullPath }
    }
  }

  if (to.name === 'login' && userStore.isLoggedIn) {
    return userStore.homePath
  }

  const roles = to.matched.flatMap((record) => record.meta.roles || [])
  if (roles.length > 0 && !roles.includes(userStore.roleCode)) {
    return { name: 'forbidden' }
  }

  if (to.meta.title) {
    document.title = `${to.meta.title} · Python 作业智能评阅系统`
  }
  return true
})

export default router