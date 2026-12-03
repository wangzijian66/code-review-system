import request from './request'

export function createSubmissionJson(payload) {
  return request.post('/submissions', payload)
}

export function createSubmissionFile(assignmentId, file) {
  const formData = new FormData()
  formData.append('assignmentId', assignmentId)
  formData.append('file', file)
  return request.post('/submissions', formData)
}

export function fetchSubmission(id) {
  return request.get(`/submissions/${id}`)
}

export function fetchSubmissionStatus(id) {
  return request.get(`/submissions/${id}/status`)
}

export function fetchSubmissionResults(id) {
  return request.get(`/submissions/${id}/results`)
}

export function fetchMySubmissions(params) {
  return request.get('/student/submissions', { params })
}