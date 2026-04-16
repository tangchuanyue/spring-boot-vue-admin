import request from '@/utils/request'

export function search(searchForm) {
  return request({
    url: '/operationLog/search',
    method: 'post',
    data: searchForm
  })
}

export function list(params) {
  return request({
    url: '/operationLog',
    method: 'get',
    params
  })
}
