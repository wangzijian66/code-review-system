import request from './request'

export function fetchDemoAssignments(params) {
  return request.get('/demo/assignments', { params })
}
