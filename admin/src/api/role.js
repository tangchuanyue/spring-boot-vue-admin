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

export function exportExcel() {
  return request({
    url: '/role/export',
    method: 'get',
    responseType: 'blob'
  })
}

export function exportTemplate() {
  return request({
    url: '/role/export/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function importPreview(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/role/import/preview',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export function executeImport(data) {
  return request({
    url: '/role/import',
    method: 'post',
    data
  })
}
