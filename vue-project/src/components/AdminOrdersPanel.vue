<script>
import { getAdminOrders, getAdminOrder } from '../api/adminOrders.js'
import { refundStatus } from '../api/refunds.js'
// 创建空白的管理员订单筛选条件
function emptyFilters() { return { orderNo: '', userId: '', username: '', status: '' } }
export default {
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return { filters: emptyFilters(), applied: emptyFilters(), orders: [], total: 0, pageNum: 1, pageSize: 10,
      loading: false, detailLoading: false, error: '', detailError: '', detail: null }
  },
  computed: {
    // 汇总当前请求状态，判断是否需要禁用重复操作
    busy() { return this.loading || this.detailLoading },
    // 根据总记录数和每页数量计算总页数
    pages() { return Math.ceil(this.total / this.pageSize) }
  },
  // 组件挂载后加载首次展示所需的数据
  mounted() { this.loadOrders() },
  methods: {
    refundStatus,
    // 将金额格式化为保留两位小数的展示文本
    price(value) { return Number(value).toFixed(2) },
    // 将接口时间转换为便于阅读的日期时间文本
    time(value) { return value ? String(value).replace('T', ' ').slice(0, 19) : '—' },
    // 将订单状态和超时关闭原因转换为中文展示
    statusText(order) {
      if (order.orderStatus === 1 && order.cancelReason === 'PAYMENT_TIMEOUT') return '超时已关闭'
      return ({ 0: '待支付', 1: '已取消', 2: '已支付', 3: '退款处理中', 4: '已退款' })[order.orderStatus] || '未知状态'
    },
    // 按已应用的筛选条件加载管理员订单分页并清理旧详情
    async loadOrders() {
      if (this.busy) return
      this.loading = true; this.error = ''; this.detail = null; this.detailError = ''
      try {
        const result = await getAdminOrders({ ...this.applied, pageNum: this.pageNum, pageSize: this.pageSize })
        this.orders = result.records; this.total = result.total
      } catch (error) { this.orders = []; this.total = 0; this.error = error.message || '订单加载失败' }
      finally { this.loading = false }
    },
    // 校验并应用筛选条件，回到第一页查询订单
    async search() {
      if (this.busy) return
      const filters = Object.fromEntries(Object.entries(this.filters).map(([key, value]) => [key, value.trim()]))
      if (filters.userId && !/^[0-9]+$/.test(filters.userId)) { this.error = '用户ID须为正整数'; return }
      this.applied = filters; this.pageNum = 1
      await this.loadOrders()
    },
    // 清空管理员订单筛选条件并重新查询
    async reset() {
      if (this.busy) return
      this.filters = emptyFilters(); this.applied = emptyFilters(); this.pageNum = 1
      await this.loadOrders()
    },
    // 使用当前筛选条件刷新管理员订单列表
    async refreshOrders() { if (this.busy) return; await this.loadOrders() },
    // 按指定方向切换订单页码并加载数据
    async page(step) { if (this.busy) return; this.pageNum += step; await this.loadOrders() },
    // 请求选中订单的管理员详情、支付流水和退款记录
    async showDetail(orderNo) {
      if (this.busy) return
      this.detailLoading = true; this.detailError = ''; this.detail = null
      try { this.detail = await getAdminOrder(orderNo) }
      catch (error) {
        this.detailError = error.message || '订单详情加载失败'
        if (error.status === 401 || error.status === 403) { this.orders = []; this.total = 0 }
      } finally { this.detailLoading = false }
    }
  }
}
</script>
<template>
  <section class="admin-orders">
    <h2>全部订单（管理员）</h2>
    <form class="filters" @submit.prevent="search">
      <label>订单号<input v-model="filters.orderNo" maxlength="64" placeholder="支持部分订单号" :disabled="busy" /></label>
      <label>用户名<input v-model="filters.username" maxlength="50" placeholder="支持部分用户名" :disabled="busy" /></label>
      <label>用户ID<input v-model="filters.userId" inputmode="numeric" placeholder="精确用户ID" :disabled="busy" /></label>
      <label>订单状态<select v-model="filters.status" :disabled="busy">
        <option value="">全部状态</option><option value="0">待支付</option><option value="1">已取消</option>
        <option value="2">已支付</option><option value="3">退款处理中</option><option value="4">已退款</option>
      </select></label>
      <div class="actions"><button type="submit" :disabled="busy">查询订单</button>
        <button type="button" @click="reset" :disabled="busy">重置筛选</button>
        <button type="button" @click="refreshOrders" :disabled="busy">刷新订单</button></div>
    </form>
    <p v-if="error" role="alert">{{ error }}</p>
    <p v-if="loading">正在加载订单…</p>
    <p v-else-if="!error && orders.length === 0">暂无符合条件的订单</p>
    <div v-else-if="!error" class="table-scroll">
      <table><thead><tr><th>订单号</th><th>买家</th><th>商品</th><th>总金额</th><th>状态</th><th>下单时间</th><th>操作</th></tr></thead>
        <tbody><tr v-for="order in orders" :key="order.orderNo">
          <td class="order-no">{{ order.orderNo }}</td><td>{{ order.buyerUsername || '历史用户' }}（ID：{{ order.userId }}）</td>
          <td><p v-for="item in order.items" :key="item.productId">{{ item.productName }} × {{ item.buyNum }}</p></td>
          <td>¥{{ price(order.totalAmount) }}</td><td>{{ statusText(order) }}</td><td>{{ time(order.createTime) }}</td>
          <td><button @click="showDetail(order.orderNo)" :disabled="busy">查看详情</button></td>
        </tr></tbody>
      </table>
    </div>
    <div v-if="total > 0" class="actions">
      <span>第{{ pageNum }} / {{ pages }}页，共{{ total }}笔订单</span>
      <button @click="page(-1)" :disabled="busy || pageNum <= 1">上一页</button>
      <button @click="page(1)" :disabled="busy || pageNum >= pages">下一页</button>
    </div>
    <p v-if="detailLoading">正在加载订单详情…</p>
    <p v-if="detailError" role="alert">{{ detailError }}</p>
    <article v-if="detail" class="order-detail">
      <div class="actions"><h3>管理员订单详情</h3><button @click="detail = null" :disabled="busy">关闭详情</button></div>
      <p>订单号：{{ detail.order.orderNo }}</p>
      <p>买家：{{ detail.order.buyerUsername || '历史用户' }}（ID：{{ detail.order.userId }}）</p>
      <p>状态：{{ statusText(detail.order) }}，总金额：¥{{ price(detail.order.totalAmount) }}</p>
      <p>下单时间：{{ time(detail.order.createTime) }}</p>
      <p v-if="detail.order.orderStatus === 0">支付截止时间：{{ time(detail.order.paymentDeadline) }}{{ detail.order.paymentExpired ? '（已超过期限）' : '' }}</p>
      <p v-if="detail.order.cancelTime">关闭时间：{{ time(detail.order.cancelTime) }}，{{ detail.order.cancelReason === 'PAYMENT_TIMEOUT' ? '未支付超时关闭' : '用户取消或历史取消' }}</p>
      <h4>下单商品快照</h4>
      <p v-for="item in detail.order.items" :key="item.productId">{{ item.productName }}：¥{{ price(item.productPrice) }} × {{ item.buyNum }}，小计 ¥{{ price(item.lineAmount) }}</p>
      <h4>下单时的收货地址</h4>
      <template v-if="detail.order.shippingAddress">
        <p>{{ detail.order.shippingAddress.receiverName }} {{ detail.order.shippingAddress.receiverPhone }}</p>
        <p>{{ detail.order.shippingAddress.province }}{{ detail.order.shippingAddress.city }}{{ detail.order.shippingAddress.district }}{{ detail.order.shippingAddress.detailAddress }}</p>
      </template><p v-else>历史订单未记录收货地址</p>
      <h4>支付记录</h4><p v-if="detail.payments.length === 0">暂无支付记录</p>
      <div v-for="payment in detail.payments" :key="payment.paymentNo">
        <p>{{ time(payment.createTime) }}，{{ payment.status === 'SUCCEEDED' ? '支付成功' : '支付失败' }}，¥{{ price(payment.amount) }}（{{ payment.channel }}）</p>
        <p>支付流水：{{ payment.paymentNo }}</p><p v-if="payment.channelTradeNo">渠道交易号：{{ payment.channelTradeNo }}，支付时间：{{ time(payment.paidTime) }}</p>
        <p v-if="payment.failureReason">{{ payment.failureReason }}</p>
      </div>
      <h4>退款售后记录</h4><p v-if="detail.refunds.length === 0">暂无退款申请</p>
      <div v-for="request in detail.refunds" :key="request.id">
        <p>申请：{{ request.requestNo }}，{{ refundStatus(request.status) }}，¥{{ price(request.amount) }}，{{ time(request.createTime) }}</p>
        <p>申请原因：{{ request.reason }}</p>
        <p v-if="request.reviewTime">审核人ID：{{ request.reviewerId }}，审核时间：{{ time(request.reviewTime) }}，说明：{{ request.reviewRemark || '—' }}</p>
        <p v-if="request.refundTime">退款完成时间：{{ time(request.refundTime) }}</p>
        <p v-for="attempt in request.attempts" :key="attempt.refundNo">退款流水：{{ attempt.refundNo }}，¥{{ price(attempt.amount) }}，{{ attempt.status === 'SUCCEEDED' ? '退款成功' : attempt.failureReason }}<span v-if="attempt.channelRefundNo">，渠道退款号：{{ attempt.channelRefundNo }}</span></p>
      </div>
    </article>
  </section>
</template>
<style scoped>
.admin-orders, .order-detail { display: grid; gap: 14px; margin: 16px 0; }
.filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 12px; align-items: end; }
.filters label { display: grid; gap: 6px; }
.filters input, .filters select { width: 100%; box-sizing: border-box; }
.actions { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
.table-scroll { overflow-x: auto; }
table { min-width: 1000px; width: 100%; }
.order-no { overflow-wrap: anywhere; min-width: 160px; }
.order-detail p { overflow-wrap: anywhere; white-space: pre-wrap; }
</style>
