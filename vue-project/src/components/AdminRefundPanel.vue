<script>
import { getAdminRefunds, reviewRefund, refundStatus } from '../api/refunds.js'
export default {
  emits: ['refund-reviewed'],
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return { records: [], total: 0, status: 'PENDING', pageNum: 1, pageSize: 10,
      loading: false, reviewing: false, remarks: {}, outcomes: {}, error: '', message: '', active: true }
  },
  computed: {
    // 汇总当前请求状态，判断是否需要禁用重复操作
    busy() { return this.loading || this.reviewing },
    // 根据总记录数和每页数量计算总页数
    pages() { return Math.ceil(this.total / this.pageSize) }
  },
  // 组件挂载后加载首次展示所需的数据
  mounted() { this.load() },
  // 组件卸载时标记审核面板失效，避免异步审核结果继续通知父组件
  beforeUnmount() { this.active = false },
  methods: {
    refundStatus,
    // 将金额格式化为保留两位小数的展示文本
    price(value) { return Number(value).toFixed(2) },
    // 将接口时间转换为便于阅读的日期时间文本
    time(value) { return value ? String(value).replace('T', ' ').slice(0, 19) : '—' },
    // 加载退款申请分页，并初始化各申请的审核说明和模拟结果
    async load() {
      if (this.loading) return
      this.loading = true
      this.error = ''
      try {
        const data = await getAdminRefunds(this)
        this.records = data.records; this.total = data.total
        for (const request of this.records) {
          this.remarks[request.id] ??= ''
          this.outcomes[request.id] ??= 'SUCCESS'
        }
      } catch (error) { this.records = []; this.total = 0; this.error = error.message || '退款申请加载失败' }
      finally { this.loading = false }
    },
    // 改变退款状态筛选后回到第一页重新加载
    async filter() { if (this.busy) return; this.pageNum = 1; await this.load() },
    // 按方向切换退款申请页码并重新加载
    async page(step) { if (this.busy) return; this.pageNum += step; await this.load() },
    // 校验审核说明，提交同意或拒绝结果并刷新退款申请列表
    async review(request, approved) {
      if (this.busy) return
      const remark = this.remarks[request.id].trim()
      if (!approved && !remark) { this.error = '拒绝退款时请填写原因'; return }
      this.reviewing = true; this.error = ''; this.message = ''
      try {
        const result = await reviewRefund(request.id, approved, remark, this.outcomes[request.id])
        this.message = result.status === 'REFUNDED' ? '整单模拟退款成功，库存已返还。'
          : result.status === 'REJECTED' ? '申请已拒绝，订单恢复已支付状态。'
          : '申请已同意，但模拟退款失败；可筛选“已同意待重试”后重试。'
        await this.load()
        if (this.records.length === 0 && this.pageNum > 1) { this.pageNum--; await this.load() }
      } catch (error) {
        this.error = (error.message || '审核请求异常') + '；请刷新申请确认结果。'
      } finally {
        this.reviewing = false
        if (this.active) this.$emit('refund-reviewed')
      }
    }
  }
}
</script>
<template>
  <section class="admin-refunds">
    <h2>退款审核（管理员）</h2>
    <div class="actions">
      <label>筛选申请
        <select v-model="status" @change="filter" :disabled="busy">
          <option value="PENDING">待审核</option><option value="APPROVED">已同意待重试</option>
          <option value="REJECTED">已拒绝</option><option value="REFUNDED">已退款</option><option value="ALL">全部</option>
        </select>
      </label>
      <button type="button" @click="load" :disabled="busy">刷新申请</button>
    </div>
    <p v-if="message" role="status">{{ message }}</p>
    <p v-if="error" role="alert">{{ error }}</p>
    <p v-if="loading">加载中…</p>
    <p v-else-if="!error && records.length === 0">暂无符合条件的申请</p>
    <article v-for="request in records" :key="request.id">
      <h3>{{ refundStatus(request.status) }} · ¥{{ price(request.amount) }}</h3>
      <p>申请：{{ request.requestNo }}，订单：{{ request.orderNo }}</p>
      <p>申请用户ID：{{ request.userId }}，时间：{{ time(request.createTime) }}</p>
      <p v-for="item in request.items" :key="item.productId">{{ item.productName }} × {{ item.buyNum }}，单价 ¥{{ price(item.productPrice) }}</p>
      <p>申请原因：{{ request.reason }}</p>
      <p v-if="request.reviewRemark">审核说明：{{ request.reviewRemark }}</p>
      <p v-if="request.reviewTime">审核人ID：{{ request.reviewerId }}，审核时间：{{ time(request.reviewTime) }}</p>
      <p v-if="request.refundTime">退款时间：{{ time(request.refundTime) }}</p>
      <ul><li v-for="attempt in request.attempts" :key="attempt.refundNo">
        {{ attempt.refundNo }}，{{ attempt.status === 'SUCCEEDED' ? '退款成功' : attempt.failureReason }}
        <span v-if="attempt.channelRefundNo">，渠道退款号：{{ attempt.channelRefundNo }}</span>
      </li></ul>
      <form v-if="request.status === 'PENDING' || request.status === 'APPROVED'" @submit.prevent="review(request, true)">
        <label v-if="request.status === 'PENDING'">审核说明（拒绝时必填）
          <textarea v-model="remarks[request.id]" rows="2" maxlength="500" :disabled="busy" />
        </label>
        <label>本次模拟退款结果
          <select v-model="outcomes[request.id]" :disabled="busy"><option value="SUCCESS">成功</option><option value="FAILURE">失败（验证重试）</option></select>
        </label>
        <div class="actions">
          <button type="submit" :disabled="busy">{{ request.status === 'APPROVED' ? '重试模拟退款' : '同意并模拟退款' }}</button>
          <button v-if="request.status === 'PENDING'" type="button" @click="review(request, false)" :disabled="busy">拒绝申请</button>
        </div>
      </form>
    </article>
    <div v-if="total > 0" class="actions">
      <span>第{{ pageNum }} / {{ pages }}页，共{{ total }}条</span>
      <button @click="page(-1)" :disabled="busy || pageNum <= 1">上一页</button>
      <button @click="page(1)" :disabled="busy || pageNum >= pages">下一页</button>
    </div>
  </section>
</template>
<style scoped>
.admin-refunds { display: grid; gap: 14px; margin: 16px 0; }
article { display: grid; gap: 8px; padding: 14px 0; }
.actions { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
textarea { width: 100%; box-sizing: border-box; }
p, li { overflow-wrap: anywhere; white-space: pre-wrap; }
</style>
