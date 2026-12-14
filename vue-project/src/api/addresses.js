// 发送收货地址请求，处理错误消息及空响应
async function addressRequest(path = '', options = {}) {
  const response = await fetch('/api/addresses' + path, {
    credentials: 'same-origin',
    ...options
  })

  if (!response.ok) {
    const data = await response.json().catch(() => null)
    throw new Error(data?.message || (
      response.status === 401 ? '登录已失效，请重新登录' : '收货地址操作失败'
    ))
  }

  return response.status === 204 ? null : response.json()
}

// 请求当前用户的收货地址列表
export function getAddresses() {
  return addressRequest()
}

// 提交新增收货地址请求并取得新地址编号
export function createAddress(form) {
  return addressRequest('', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(form)
  })
}

// 提交指定地址的修改请求
export function updateAddress(id, form) {
  return addressRequest('/' + id, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(form)
  })
}

// 请求将指定地址设为默认地址
export function setDefaultAddress(id) {
  return addressRequest('/' + id + '/default', { method: 'PATCH' })
}

// 请求删除指定收货地址
export function deleteAddress(id) {
  return addressRequest('/' + id, { method: 'DELETE' })
}
