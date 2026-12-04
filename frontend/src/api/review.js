import request from './request'

export function fetchReviewQueue(params) {
  return request.get('/reviews/queue', { params })
}

export function fetchReviewDetail(submissionId) {
  return request.get(`/reviews/${submissionId}`)
}

export function submitReview(submissionId, payload) {
  return request.post(`/reviews/${submissionId}`, payload)
}