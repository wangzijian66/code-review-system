import request from './request'

export function login(credentials) {
  return request.post('/auth/login', credentials)
}

export function getCurrentUser() {
  return request.get('/auth/me')
}
