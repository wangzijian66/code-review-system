import request from './request'

export function fetchCourses(params) {
  return request.get('/courses', { params })
}

export function createCourse(payload) {
  return request.post('/courses', payload)
}

export function updateCourse(id, payload) {
  return request.put(`/courses/${id}`, payload)
}

export function deleteCourse(id) {
  return request.delete(`/courses/${id}`)
}

export function fetchCourseClasses(id) {
  return request.get(`/courses/${id}/classes`)
}

export function bindCourseClasses(id, classIds) {
  return request.post(`/courses/${id}/classes`, { classIds })
}

export function unbindCourseClass(id, classId) {
  return request.delete(`/courses/${id}/classes/${classId}`)
}
