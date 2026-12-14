// 发送购物车请求，处理响应数据与错误消息
async function cartRequest(path = '', options = {}) {
  const response = await fetch('/api/cart' + path, {
    credentials: 'same-origin',
    ...options
  })
  if (!response.ok) {
    const data = await response.json().catch(() => null)
    throw new Error(data?.message || (
      response.status === 401 ? '登录已失效，请重新登录' : '购物车操作失败'
    ))
  }
  return response.status === 204 ? null : response.json()
}

// 请求当前用户购物车及勾选金额汇总
export function getCart() {
  return cartRequest()
}

// 提交商品编号和数量，将商品加入购物车
export function addCartItem(productId, quantity) {
  return cartRequest('/items', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ productId, quantity })
  })
}

// 请求修改某条购物车记录的数量
export function updateCartQuantity(id, quantity) {
  return cartRequest('/items/' + id + '/quantity', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ quantity })
  })
}

// 请求修改某条购物车记录的勾选状态
export function updateCartChecked(id, checked) {
  return cartRequest('/items/' + id + '/checked', {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ checked })
  })
}

// 请求全选可购买商品或取消全部勾选
export function updateAllCartChecked(checked) {
  return cartRequest('/checked', {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ checked })
  })
}

// 请求删除指定购物车记录
export function deleteCartItem(id) {
  return cartRequest('/items/' + id, { method: 'DELETE' })
}
