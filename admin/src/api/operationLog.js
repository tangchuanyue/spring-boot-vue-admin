import request from '@/utils/request'

export function list(params) {
  return request({
    url: '/operation-log',
    method: 'get',
    params
  })
}

export function search(data) {
  return request({
    url: '/operation-log/search',
    method: 'post',
    data
  })
}

export function detail(id) {
  return request({
    url: '/operation-log/' + id,
    method: 'get'
  })
}
