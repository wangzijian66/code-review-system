import axios from 'axios'
import { clearAuthStorage, getStoredToken } from '@/utils/auth'

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 10000
})

request.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      const error = new Error(body.message || '请求失败')
      error.code = body.code
      error.response = response
      return Promise.reject(error)
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    if (status === 401 && window.location.pathname !== '/login') {
      clearAuthStorage()
      const redirect = encodeURIComponent(
        `${window.location.pathname}${window.location.search}`
      )
      window.location.replace(`/login?redirect=${redirect}`)
    }
    error.message =
      error.response?.data?.message || error.message || '网络请求失败，请稍后重试'
    return Promise.reject(error)
  }
)

export default request
