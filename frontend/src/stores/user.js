import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getCurrentUser, login as loginApi } from '@/api/auth'
import {
  clearAuthStorage,
  getStoredToken,
  getStoredUser,
  setStoredToken,
  setStoredUser
} from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(getStoredToken())
  const user = ref(getStoredUser())
  const initialized = ref(false)
  const loginLoading = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value && user.value))
  const roleCode = computed(() => user.value?.roleCode || '')
  const homePath = computed(() => {
    if (roleCode.value === 'TEACHER') {
      return '/teacher/dashboard'
    }
    if (roleCode.value === 'STUDENT') {
      return '/student/assignments'
    }
    return '/login'
  })

  async function login(credentials) {
    loginLoading.value = true
    try {
      const response = await loginApi(credentials)
      const data = response.data
      token.value = data.token
      user.value = data.user
      setStoredToken(data.token)
      setStoredUser(data.user)
      initialized.value = true
      return data.user
    } finally {
      loginLoading.value = false
    }
  }

  async function restoreSession() {
    if (!token.value) {
      initialized.value = true
      return false
    }
    try {
      const response = await getCurrentUser()
      user.value = response.data
      setStoredUser(response.data)
      return true
    } catch {
      clearSession()
      return false
    } finally {
      initialized.value = true
    }
  }

  function clearSession() {
    token.value = ''
    user.value = null
    initialized.value = true
    clearAuthStorage()
  }

  return {
    token,
    user,
    initialized,
    loginLoading,
    isLoggedIn,
    roleCode,
    homePath,
    login,
    restoreSession,
    clearSession
  }
})
