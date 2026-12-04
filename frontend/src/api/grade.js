import request from './request'

export function fetchGrades(params) {
  return request.get('/grades', { params })
}

export function fetchMyGrades(params) {
  return request.get('/grades/my', { params })
}

export function publishGrade(id) {
  return request.post(`/grades/${id}/publish`)
}