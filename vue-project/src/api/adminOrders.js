// 发送管理员订单请求，解析响应并统一处理错误
async function request(path) {
  const response = await fetch('/api/admin/orders' + path)
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    const error = new Error(data?.message || '管理员订单查询失败')
    error.status = response.status
    throw error
  }
  return data
}
// 按筛选和分页条件请求管理员订单列表
export function getAdminOrders({ pageNum, pageSize, orderNo, userId, username, status }) {
  const params = new URLSearchParams({ pageNum: String(pageNum), pageSize: String(pageSize), orderNo, username })
  if (userId !== '') params.set('userId', userId)
  if (status !== '') params.set('status', status)
  return request('?' + params)
}
// 按订单号请求管理员订单详情及支付退款记录
export function getAdminOrder(orderNo) {
  return request('/' + encodeURIComponent(orderNo))
}
