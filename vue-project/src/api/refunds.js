// 发送退款相关请求，统一解析数据和服务端错误
async function request(path, options = {}) {
  const response = await fetch('/api' + path, options)
  const data = await response.json().catch(() => null)
  if (!response.ok) throw new Error(data?.message || '退款操作失败')
  return data
}
// 请求当前用户指定订单的退款申请历史
export function getRefunds(orderNo) {
  return request(`/orders/${encodeURIComponent(orderNo)}/refunds`)
}
// 为指定订单提交整单退款原因
export function applyRefund(orderNo, reason) {
  return request(`/orders/${encodeURIComponent(orderNo)}/refunds`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ reason })
  })
}
// 按状态和分页条件请求管理员退款申请列表
export function getAdminRefunds({ status, pageNum, pageSize }) {
  return request('/admin/refunds?' + new URLSearchParams({ status, pageNum: String(pageNum), pageSize: String(pageSize) }))
}
// 提交退款审核意见及模拟退款结果，或重试已同意的退款
export function reviewRefund(id, approved, remark, outcome = 'SUCCESS') {
  return request(`/admin/refunds/${id}/review`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ approved, remark, outcome })
  })
}
// 将退款申请状态转换为中文说明
export function refundStatus(value) {
  return ({ PENDING: '待审核', APPROVED: '已同意，退款待重试', REJECTED: '已拒绝', REFUNDED: '退款完成' })[value] || value
}
