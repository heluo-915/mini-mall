<script>
import RefundPanel from './RefundPanel.vue'
import { getOrder, cancelOrder as cancelOrderApi, mockPayOrder, getOrderPayments } from '../api/orders.js'

export default {
    components: { RefundPanel },
    emits: ['order-cancelled', 'payment-changed', 'refund-changed'],
    props: {
        latestOrderNo: { type: String, default: '' }
    },
    // 初始化当前组件的数据、表单或界面状态
    data() {
        return {
            refundBusy: false,
            refundMessage: '',
            queryOrderNo: '',
            orderDetail: null,
            orderQueryLoading: false,
            orderQueryError: '',
            cancelLoading: false,
            cancelMessage: '',
            paymentLoading: false,
            paymentMessage: '',
            showHistory: false,
            history: [],
            historyLoading: false,
            historyError: '',
            active: true
        }
    },
    computed: {
        // 汇总当前请求状态，判断是否需要禁用重复操作
        busy() {
            return this.refundBusy || this.orderQueryLoading || this.cancelLoading || this.paymentLoading || this.historyLoading
        },
        // 将订单状态及超时关闭原因转换为中文说明
        orderStatusText() {
            if (this.orderDetail?.orderStatus === 1 && this.orderDetail.cancelReason === 'PAYMENT_TIMEOUT') return '超时已关闭'
            return ({ 0: '待支付', 1: '已取消', 2: '已支付', 3: '退款处理中', 4: '已退款' })[this.orderDetail?.orderStatus] || '未知状态'
        }
    },
    watch: {
        // 收到最新订单号时自动打开该订单详情
        latestOrderNo(value) {
            if (value) this.showOrder(value)
        }
    },
    // 组件卸载时标记页面失效，避免异步结果继续触发页面联动
    beforeUnmount() {
        this.active = false
    },
    methods: {
        // 将金额格式化为保留两位小数的展示文本
        formatPrice(value) {
            return Number(value).toFixed(2)
        },
        // 将接口时间转换为便于阅读的日期时间文本
        formatTime(value) {
            return value ? String(value).replace('T', ' ').slice(0, 19) : '—'
        },
        // 退款操作后重新加载当前订单，并通知父组件刷新关联数据
        async handleRefundChanged(message) {
            const orderNo = this.orderDetail?.orderNo
            if (orderNo) await this.loadOrder(orderNo)
            this.refundMessage = message
            if (this.active) this.$emit('refund-changed')
        },
        // 请求指定订单详情并更新查询状态及错误提示
        async loadOrder(orderNo) {
            this.orderQueryLoading = true
            this.orderQueryError = ''
            this.orderDetail = null
            try {
                this.orderDetail = await getOrder(orderNo)
            } catch (error) {
                this.orderQueryError = error.message || '订单查询失败'
            } finally {
                this.orderQueryLoading = false
            }
        },
        // 检查订单号并清理旧操作提示，再执行订单查询
        async queryOrder() {
            if (this.busy) return
            const orderNo = this.queryOrderNo.trim()
            this.cancelMessage = ''
            this.paymentMessage = ''
            this.refundMessage = ''
            this.history = []
            this.showHistory = false
            this.historyError = ''
            if (!orderNo) {
                this.orderDetail = null
                this.orderQueryError = '请输入订单编号'
                return
            }
            await this.loadOrder(orderNo)
        },
        // 接收外部选择的订单号，填入查询框并加载订单
        async showOrder(orderNo) {
            if (this.busy) return
            this.queryOrderNo = orderNo
            await this.queryOrder()
        },
        // 请求指定订单的支付流水列表
        async loadHistory(orderNo) {
            this.historyLoading = true
            this.historyError = ''
            try {
                this.history = await getOrderPayments(orderNo)
            } catch (error) {
                this.history = []
                this.historyError = error.message || '支付记录加载失败'
            } finally {
                this.historyLoading = false
            }
        },
        // 展开当前订单的支付记录并加载流水
        async showPaymentHistory() {
            if (this.busy || !this.orderDetail) return
            this.showHistory = true
            await this.loadHistory(this.orderDetail.orderNo)
        },
        // 发起指定结果的模拟支付，完成后重新查询订单并通知父组件
        async pay(outcome) {
            if (this.busy || this.orderDetail?.orderStatus !== 0 || this.orderDetail.paymentExpired) return
            const orderNo = this.orderDetail.orderNo
            this.paymentLoading = true
            this.paymentMessage = ''
            this.cancelMessage = ''
            let message
            try {
                const payment = await mockPayOrder(orderNo, outcome)
                message = payment.status === 'SUCCEEDED'
                    ? '模拟支付成功，未发生真实扣款。'
                    : payment.failureReason || '模拟支付失败，可重新支付。'
            } catch (error) {
                message = (error.message || '支付请求异常') + '；请查询订单或支付记录确认结果后再决定是否重试。'
            } finally {
                await this.loadOrder(orderNo)
                if (this.showHistory) await this.loadHistory(orderNo)
                this.paymentMessage = message
                this.paymentLoading = false
                if (this.active) this.$emit('payment-changed')
            }
        },
        // 取消当前待支付订单，并通知父组件更新订单和库存展示
        async cancelOrder() {
            if (this.busy || this.orderDetail?.orderStatus !== 0) return
            const orderNo = this.orderDetail.orderNo
            const productIds = this.orderDetail.items.map(item => item.productId)
            this.cancelLoading = true
            this.cancelMessage = ''
            this.paymentMessage = ''
            let message
            try {
                await cancelOrderApi(orderNo)
                if (this.active) this.$emit('order-cancelled', productIds)
                message = '订单取消成功'
            } catch (error) {
                message = (error.message || '取消请求异常') + '；请查询订单确认取消结果。'
            } finally {
                await this.loadOrder(orderNo)
                this.cancelMessage = message
                this.cancelLoading = false
            }
        }
    }
}
</script>

<template>
    <section class="order-panel">
        <h2>订单面板</h2>
        <form class="order-query" @submit.prevent="queryOrder">
            <input v-model="queryOrderNo" placeholder="请输入订单编号" :disabled="busy" aria-label="订单编号" />
            <button type="submit" :disabled="busy">{{ orderQueryLoading ? '查询中…' : '查询订单' }}</button>
        </form>
        <p v-if="orderQueryError" role="alert">{{ orderQueryError }}</p>
        <div v-if="orderDetail" class="order-detail">
            <p>订单编号：{{ orderDetail.orderNo }}</p>
            <ul>
                <li v-for="item in orderDetail.items" :key="item.productId">
                    {{ item.productName }}：¥{{ formatPrice(item.productPrice) }} × {{ item.buyNum }}，
                    小计 ¥{{ formatPrice(item.lineAmount) }}
                </li>
            </ul>
            <div v-if="orderDetail.shippingAddress">
                <h3>下单时的收货地址</h3>
                <p>{{ orderDetail.shippingAddress.receiverName }} {{ orderDetail.shippingAddress.receiverPhone }}</p>
                <p>{{ orderDetail.shippingAddress.province }}{{ orderDetail.shippingAddress.city }}{{ orderDetail.shippingAddress.district }}{{ orderDetail.shippingAddress.detailAddress }}</p>
            </div>
            <p v-else>历史订单未记录收货地址</p>
            <p>总金额：¥{{ formatPrice(orderDetail.totalAmount) }}</p>
            <p>状态：{{ orderStatusText }}</p>
            <p v-if="orderDetail.cancelReason === 'PAYMENT_TIMEOUT'">未在支付期限内完成支付，订单已自动关闭，库存已返还。</p>
            <p v-if="orderDetail.cancelTime">关闭时间：{{ formatTime(orderDetail.cancelTime) }}</p>
            <template v-if="orderDetail.orderStatus === 0">
                <p>支付截止时间：{{ formatTime(orderDetail.paymentDeadline) }}。超时后后台将自动关闭订单并返还库存。</p>
                <p v-if="orderDetail.paymentExpired" role="alert">已超过支付期限，不能继续支付，请稍后刷新订单查看自动关闭结果。</p>
                <p>当前为模拟支付，金额取自订单，不发生真实扣款。</p>
                <div class="order-actions">
                    <button type="button" @click="pay('SUCCESS')" :disabled="busy || orderDetail.paymentExpired">
                        {{ paymentLoading ? '支付处理中…' : '模拟支付' }}
                    </button>
                    <button type="button" @click="pay('FAILURE')" :disabled="busy || orderDetail.paymentExpired">测试支付失败</button>
                    <button type="button" @click="cancelOrder" :disabled="busy">
                        {{ cancelLoading ? '取消中…' : '取消订单' }}
                    </button>
                </div>
            </template>
            <div v-if="orderDetail.payment?.status === 'SUCCEEDED'">
                <h3>支付结果</h3>
                <p>支付流水号：{{ orderDetail.payment.paymentNo }}</p>
                <p>渠道：{{ orderDetail.payment.channel === 'MOCK' ? '模拟支付' : orderDetail.payment.channel }}</p>
                <p>渠道交易号：{{ orderDetail.payment.channelTradeNo }}</p>
                <p>支付金额：¥{{ formatPrice(orderDetail.payment.amount) }}</p>
                <p>支付时间：{{ formatTime(orderDetail.payment.paidTime) }}</p>
            </div>
            <RefundPanel v-if="orderDetail.orderStatus >= 2" :key="orderDetail.orderNo"
                :order="orderDetail" :disabled="busy" @busy-change="refundBusy = $event"
                @refund-changed="handleRefundChanged" />
            <button type="button" @click="showPaymentHistory" :disabled="busy">
                {{ historyLoading ? '加载中…' : '查看支付记录' }}
            </button>
            <div v-if="showHistory">
                <p v-if="historyError" role="alert">{{ historyError }}</p>
                <p v-else-if="!historyLoading && history.length === 0">暂无支付记录</p>
                <ul v-else>
                    <li v-for="payment in history" :key="payment.paymentNo">
                        {{ formatTime(payment.createTime) }}，{{ payment.paymentNo }}，
                        ¥{{ formatPrice(payment.amount) }}，{{ payment.status === 'SUCCEEDED' ? '成功' : '失败' }}
                        <span v-if="payment.failureReason">：{{ payment.failureReason }}</span>
                    </li>
                </ul>
            </div>
        </div>
        <p v-if="refundMessage" role="status">{{ refundMessage }}</p>
        <p v-if="paymentMessage" role="status">{{ paymentMessage }}</p>
        <p v-if="cancelMessage" role="status">{{ cancelMessage }}</p>
    </section>
</template>

<style scoped>
.order-panel, .order-detail { display: grid; gap: 12px; }
.order-query, .order-actions { display: flex; flex-direction: row; flex-wrap: wrap; gap: 8px; }
.order-query input { flex: 1; min-width: 180px; }
li { overflow-wrap: anywhere; }
</style>
