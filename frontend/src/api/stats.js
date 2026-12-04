import request from './request'

export function fetchTeacherStats() {
  return request.get('/stats/teacher')
}

export function fetchStudentStats() {
  return request.get('/stats/student')
}
