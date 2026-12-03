import request from './request'

export function triggerAiReview(submissionId) {
  return request.post(`/submissions/${submissionId}/ai-review`)
}

export function fetchSubmissionAiReview(submissionId) {
  return request.get(`/submissions/${submissionId}/ai-review`)
}

export function fetchAiReviews(params) {
  return request.get('/ai-reviews', { params })
}
