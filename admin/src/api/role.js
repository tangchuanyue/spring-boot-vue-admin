import request from '@/utils/request'

export function listRoleWithPermission(params) {
  return request({
    url: '/role/permission',
    method: 'get',
    params
  })
}

export function list(params) {
  return request({
    url: '/role',
    method: 'get',
    params
  })
}

export function listResourcePermission(params) {
  return request({
    url: '/permission',
    method: 'get',
    params
  })
}

export function add(roleForm) {
  return request({
    url: '/role',
    method: 'post',
    data: roleForm
  })
}

export function update(roleForm) {
  return request({
    url: '/role',
    method: 'put',
    data: roleForm
  })
}

export function remove(roleId) {
  return request({
    url: '/role/' + roleId,
    method: 'delete'
  })
}

export function updateAccountRole(account) {
  return request({
    url: '/account/role',
    method: 'put',
    data: account
  })
}

// Excel导入导出相关接口
export function exportExcel() {
  return request({
    url: '/role/export',
    method: 'get',
    responseType: 'blob'
  })
}

export function downloadTemplate() {
  return request({
    url: '/role/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function importExcel(data) {
  return request({
    url: '/role/import',
    method: 'post',
    data: data,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
