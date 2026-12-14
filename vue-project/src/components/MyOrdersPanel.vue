<script>
import { getMyOrders } from '../api/orders.js'
export default {
    emits: ['order-selected'],
    // 初始化当前组件的数据、表单或界面状态
    data() {
        return {
            orders: [],
            total: 0,
            pageNum: 1,
            pageSize: 5,
            loading: false,
            error: ''
        }
    },
    // 组件挂载后加载首次展示所需的数据
    mounted() {
        this.loadOrders()
    },
    computed: {
        // 根据总记录数和每页数量计算总页数
        totalPages() {
            return Math.ceil(this.total / this.pageSize)
        }
    },
    methods: {
        // 按当前页码加载本人订单，并同步总数及错误提示
        async loadOrders() {
            if (this.loading) return

            this.loading = true
            this.error = ''

            try {
                const data = await getMyOrders({
                    pageNum: this.pageNum,
                    pageSize: this.pageSize
                })

                this.orders = data.records
                this.total = data.total
            } catch (error) {
                this.orders = []
                this.total = 0
                this.error = error.message || '加载订单失败'
                console.error(error)
            } finally {
                this.loading = false
            }
        },
        // 将金额格式化为保留两位小数的展示文本
        formatPrice(value) {
            return Number(value).toFixed(2)
        },
        // 将订单状态及超时关闭原因转换为中文说明
        orderStatusText(status, cancelReason) {
            if (status === 1 && cancelReason === 'PAYMENT_TIMEOUT') return '超时已关闭'
            if (status === 0) return '待支付'
            if (status === 1) return '已取消'
            if (status === 2) return '已支付'
            if (status === 3) return '退款处理中'
            if (status === 4) return '已退款'
            return '未知状态'
        },
        // 切换到上一页并重新加载当前列表
        async prevPage() {
            if (this.loading || this.pageNum <= 1) return

            this.pageNum--
            await this.loadOrders()
        },
        // 切换到下一页并重新加载当前列表
        async nextPage() {
            if (this.loading || this.pageNum >= this.totalPages) return

            this.pageNum++
            await this.loadOrders()
        },
        // 回到第一页重新加载本人订单
        async refreshOrders() {
            if (this.loading) return

            this.pageNum = 1
            await this.loadOrders()
        },
        // 将接口时间转换为便于阅读的日期时间文本
        formatTime(value) {
            if (!value) return '—'

            return String(value).replace('T', ' ').slice(0, 19)
        }
    }
}
</script>

<template>
    <section>
        <h2>我的订单</h2>
        <button @click="refreshOrders" :disabled="loading">
            {{ loading ? '刷新中...' : '刷新订单' }}
        </button>
        <p v-if="loading">正在加载订单...</p>
        <p v-else-if="error">{{ error }}</p>
        <p v-else-if="orders.length === 0">暂无订单</p>
        <div v-else class="table-scroll">
            <table>
                <thead>
                    <tr>
                        <th>订单编号</th>
                        <th>商品</th>

                        <th>总金额</th>
                        <th>状态</th>
                        <th>下单时间</th>
                        <th>操作</th>
                    </tr>
                </thead>

                <tbody>
                    <tr v-for="order in orders" :key="order.orderNo">
                        <td>{{ order.orderNo }}</td>
                        <td>
                            <p v-for="item in order.items" :key="item.productId">
                                {{ item.productName }} × {{ item.buyNum }}（¥{{ formatPrice(item.productPrice) }}）
                            </p>
                        </td>
                        <td>¥{{ formatPrice(order.totalAmount) }}</td>
                        <td>{{ orderStatusText(order.orderStatus, order.cancelReason) }}</td>
                        <td>{{ formatTime(order.createTime) }}</td>
                        <td>
                            <button @click="$emit('order-selected', order.orderNo)">
                                查看详情
                            </button>
                        </td>
                    </tr>
                </tbody>
            </table>
        </div>
        <div v-if="!loading && !error && total > 0">
            <p>
                当前第{{ pageNum }}页，共{{ totalPages }}页，
                每页{{ pageSize }}条，共{{ total }}笔订单
            </p>

            <button @click="prevPage" :disabled="loading || pageNum <= 1">
                上一页
            </button>

            <button @click="nextPage" :disabled="loading || pageNum >= totalPages">
                下一页
            </button>
        </div>
    </section>
</template>
<style scoped>
table {
    width: 100%;
    border-collapse: collapse;
    margin-top: 12px;
}

th,
td {
    padding: 8px 12px;
    text-align: left;
    border-bottom: 1px solid #ddd;
}

th,
td:last-child,
button {
    white-space: nowrap;
}
.table-scroll {
  width: 100%;
  overflow-x: auto;
}

table {
  min-width: 900px;
}

th,
td {
  white-space: nowrap;
}
</style>