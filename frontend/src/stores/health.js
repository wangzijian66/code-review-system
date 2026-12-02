import { ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchHealth } from '@/api/health'

export const useHealthStore = defineStore('health', () => {
  const body = ref(null)
  const status = ref('CHECKING')
  const loading = ref(false)
  const error = ref('')
  const checkedAt = ref('')

  async function check() {
    loading.value = true
    error.value = ''

    try {
      const result = await fetchHealth()
      body.value = result
      status.value = result?.code === 0 && result?.data?.status === 'UP' ? 'UP' : 'UNKNOWN'
      checkedAt.value = new Date().toLocaleString('zh-CN', { hour12: false })
    } catch (requestError) {
      body.value = null
      status.value = 'DOWN'
      error.value = requestError?.response?.data?.message || requestError?.message || '无法连接后端服务'
    } finally {
      loading.value = false
    }
  }

  return {
    body,
    status,
    loading,
    error,
    checkedAt,
    check
  }
})
