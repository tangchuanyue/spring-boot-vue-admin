import request from '@/utils/request'

export function search(searchForm) {
  return request({
    url: '/account/search',
    method: 'post',
    data: searchForm
  })
}

export function list(params) {
  return request({
    url: '/account',
    method: 'get',
    params
  })
}

export function validatePassword(accountForm) {
  return request({
    url: '/account/password',
    method: 'post',
    data: accountForm
  })
}

export function update(accountForm) {
  return request({
    url: '/account/detail',
    method: 'put',
    data: accountForm
  })
}

export function updateAccount(accountForm) {
  return request({
    url: '/account/' + accountForm.Id,
    method: 'put',
    data: accountForm
  })
}

export function remove(accountId) {
  return request({
    url: '/account/' + accountId,
    method: 'delete'
  })
}

export function register(accountForm) {
  return request({
    url: '/account',
    method: 'post',
    data: accountForm
  })
}

export function login(accountForm) {
  return request({
    url: '/account/token',
    method: 'post',
    data: accountForm
  })
}

export function detail() {
  return request({
    url: '/account/detail',
    method: 'get'
  })
}

export function logout() {
  return request({
    url: '/account/token',
    method: 'delete'
  })
}

export function exportExcel() {
  return request({
    url: '/account/export',
    method: 'get',
    responseType: 'blob'
  })
}

export function exportTemplate() {
  return request({
    url: '/account/export/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function importPreview(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/account/import/preview',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export function executeImport(data) {
  return request({
    url: '/account/import',
    method: 'post',
    data
  })
}
