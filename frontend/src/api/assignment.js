import request from './request'

export function fetchAssignments(params) {
  return request.get('/assignments', { params })
}

export function fetchAssignment(id) {
  return request.get(`/assignments/${id}`)
}

export function createAssignment(payload) {
  return request.post('/assignments', payload)
}

export function updateAssignment(id, payload) {
  return request.put(`/assignments/${id}`, payload)
}

export function deleteAssignment(id) {
  return request.delete(`/assignments/${id}`)
}

export function publishAssignment(id) {
  return request.post(`/assignments/${id}/publish`)
}

export function batchPublishAssignments(ids) {
  return request.post('/assignments/batch-publish', { ids })
}

export function fetchRubrics(id) {
  return request.get(`/assignments/${id}/rubrics`)
}

export function saveRubrics(id, items) {
  return request.put(`/assignments/${id}/rubrics`, { items })
}

export function fetchTestCases(id) {
  return request.get(`/assignments/${id}/test-cases`)
}

export function saveTestCases(id, items) {
  return request.put(`/assignments/${id}/test-cases`, { items })
}

export function aiSuggestAssignment(payload) {
  return request.post('/assignments/ai-suggest', payload, { timeout: 90000 })
}

export function fetchStudentAssignments(params) {
  return request.get('/student/assignments', { params })
}

export function fetchStudentAssignment(id) {
  return request.get(`/student/assignments/${id}`)
}
