import request from './request'

export function fetchClasses(params) {
  return request.get('/classes', { params })
}

export function createClass(payload) {
  return request.post('/classes', payload)
}

export function updateClass(id, payload) {
  return request.put(`/classes/${id}`, payload)
}

export function deleteClass(id) {
  return request.delete(`/classes/${id}`)
}

export function fetchClassStudents(id, params) {
  return request.get(`/classes/${id}/students`, { params })
}

export function addClassStudents(id, studentIds) {
  return request.post(`/classes/${id}/students`, { studentIds })
}

export function removeClassStudent(id, studentId) {
  return request.delete(`/classes/${id}/students/${studentId}`)
}

export function fetchStudents(params) {
  return request.get('/students', { params })
}
