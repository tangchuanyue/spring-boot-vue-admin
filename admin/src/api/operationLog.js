import request from '@/utils/request'

export function list(params) {
  return request({
    url: '/operation-log',
    method: 'get',
    params
  })
}

export function search(searchForm) {
  return request({
    url: '/operation-log/search',
    method: 'post',
    data: searchForm
  })
}
