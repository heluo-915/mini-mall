<script>
import ProductImage from './ProductImage.vue'
import { getAddresses } from '../api/addresses.js'
import { checkoutCart } from '../api/orders.js'
import {
  getCart,
  updateCartQuantity,
  updateCartChecked,
  updateAllCartChecked,
  deleteCartItem
} from '../api/cart.js'

// 创建空购物车及零金额、零数量的初始汇总
function emptyCart() {
  return {
    items: [],
    checkedItemCount: 0,
    checkedQuantity: 0,
    checkedAmount: 0,
    invalidCheckedCount: 0,
    checkoutReady: false
  }
}

export default {
  components: { ProductImage },
  emits: ['order-created'],
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      checkoutOpen: false,
      addresses: [],
      addressId: '',
      cart: emptyCart(),
      quantities: {},
      loading: false,
      mutating: false,
      loadError: '',
      error: '',
      message: ''
    }
  },
  computed: {
    // 汇总当前请求状态，判断是否需要禁用重复操作
    busy() {
      return this.loading || this.mutating
    },
    // 判断当前可购买的购物车商品是否全部被勾选
    allChecked() {
      const available = this.cart.items.filter(item => item.available)
      return available.length > 0 && available.every(item => item.checked)
    }
  },
  // 组件挂载后加载首次展示所需的数据
  mounted() {
    this.refreshCart()
  },
  methods: {
    // 加载收货地址并展开本次订单的结算确认表单
    async openCheckout() {
      if (this.busy) return
      this.mutating = true
      this.error = ''
      try {
        await this.refreshCart()
        this.addresses = await getAddresses()
        if (!this.addresses.some(address => address.id === this.addressId)) {
          this.addressId = this.addresses.find(address => address.isDefault)?.id || ''
        }
        this.checkoutOpen = true
      } catch (error) {
        this.error = error.message || '结算信息加载失败'
      } finally { this.mutating = false }
    },
    // 提交勾选商品及地址结算，成功后通知父组件展示新订单
    async checkout() {
      if (this.busy || !this.cart.checkoutReady || !this.addressId) return
      if (this.cart.items.some(item => item.checked && this.quantities[item.id] !== item.quantity)) {
        this.error = '请先点击更新数量，再提交订单'
        return
      }
      this.mutating = true
      this.error = ''
      this.message = ''
      try {
        const data = await checkoutCart(this.addressId)
        this.checkoutOpen = false
        this.message = '下单成功，订单编号：' + data.orderNo
        await this.refreshCart()
        this.$emit('order-created', data.orderNo)
      } catch (error) {
        await this.refreshCart()
        this.error = (error.message || '下单请求异常') + '；请刷新我的订单确认结果后再决定是否重试。'
      } finally { this.mutating = false }
    },
    // 将金额格式化为保留两位小数的展示文本
    formatPrice(value) {
      return Number(value).toFixed(2)
    },
    // 加载最新购物车并同步可编辑的商品数量
    async refreshCart() {
      if (this.loading) return
      this.loading = true
      this.loadError = ''
      this.error = ''
      try {
        this.cart = await getCart()
        this.quantities = Object.fromEntries(
          this.cart.items.map(item => [item.id, item.quantity])
        )
      } catch (error) {
        this.cart = emptyCart()
        this.quantities = {}
        this.loadError = error.message || '购物车加载失败'
      } finally {
        this.loading = false
      }
    },
    // 统一处理购物车修改请求、成功提示、错误和列表刷新
    async change(operation, successMessage) {
      if (this.busy) return
      this.mutating = true
      this.error = ''
      this.message = ''
      try {
        await operation()
        this.message = successMessage
        await this.refreshCart()
      } catch (error) {
        this.error = error.message || '购物车操作失败'
      } finally {
        this.mutating = false
      }
    },
    // 校验输入数量并提交选中购物车记录的数量修改
    async saveQuantity(item) {
      const quantity = this.quantities[item.id]
      if (!Number.isInteger(quantity) || quantity < 1 || quantity > 999) {
        this.error = '数量须为1到999的整数'
        return
      }
      await this.change(() => updateCartQuantity(item.id, quantity), '数量已更新')
    },
    // 提交单个购物车商品的勾选或取消勾选
    async toggleItem(item, event) {
      const checked = event.target.checked
      event.target.checked = item.checked
      await this.change(() => updateCartChecked(item.id, checked), '勾选状态已更新')
    },
    // 提交可购买商品全选或取消全部勾选
    async toggleAll(event) {
      const checked = event.target.checked
      event.target.checked = this.allChecked
      await this.change(() => updateAllCartChecked(checked), checked ? '已勾选可购买商品' : '已取消全部勾选')
    },
    // 删除指定购物车记录并刷新购物车汇总
    async remove(item) {
      await this.change(() => deleteCartItem(item.id), '商品已移出购物车')
    }
  }
}
</script>

<template>
  <section class="cart-panel">
    <div class="cart-heading">
      <h2>购物车</h2>
      <button type="button" @click="refreshCart" :disabled="busy">
        {{ loading ? '加载中…' : '刷新购物车' }}
      </button>
    </div>
    <p v-if="message" role="status">{{ message }}</p>
    <p v-if="error" role="alert">{{ error }}</p>

    <p v-if="loading">正在加载购物车…</p>
    <p v-else-if="loadError" role="alert">{{ loadError }}</p>
    <p v-else-if="cart.items.length === 0">购物车暂无商品，可以在商品详情中添加。</p>
    <template v-else>
      <label class="cart-check">
        <input type="checkbox" :checked="allChecked" :disabled="busy" @change="toggleAll" />
        全选可购买商品
      </label>

      <div class="cart-table-scroll">
        <table>
          <thead>
            <tr>
              <th>选择</th>
              <th>图片</th>
              <th>商品</th>
              <th>当前单价</th>
              <th>数量</th>
              <th>当前小计</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in cart.items" :key="item.id">
              <td>
                <input
                  type="checkbox"
                  :aria-label="'勾选' + (item.productName || '失效商品')"
                  :checked="item.checked"
                  :disabled="busy || (!item.available && !item.checked)"
                  @change="toggleItem(item, $event)"
                />
              </td>
              <td><ProductImage :image-url="item.imageUrl" :name="item.productName || '失效商品'" /></td>
              <td>{{ item.productName || '商品已不存在' }}</td>
              <td>{{ item.productPrice == null ? '—' : '¥' + formatPrice(item.productPrice) }}</td>
              <td>
                <form class="cart-quantity" @submit.prevent="saveQuantity(item)">
                  <input
                    v-model.number="quantities[item.id]"
                    type="number"
                    min="1"
                    max="999"
                    step="1"
                    :aria-label="'修改' + (item.productName || '商品') + '数量'"
                    :disabled="busy || item.status !== 1"
                  />
                  <button type="submit" :disabled="busy || item.status !== 1 || quantities[item.id] === item.quantity">
                    更新数量
                  </button>
                </form>
              </td>
              <td>¥{{ formatPrice(item.lineAmount) }}</td>
              <td>{{ item.available ? '可购买，库存' + item.stock : item.unavailableReason }}</td>
              <td><button type="button" @click="remove(item)" :disabled="busy">删除</button></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="cart-summary">
        <button type="button" @click="openCheckout" :disabled="busy || !cart.checkoutReady">去结算</button>
        <form v-if="checkoutOpen" @submit.prevent="checkout">
          <h3>确认本次订单</h3>
          <p v-for="item in cart.items.filter(row => row.checked)" :key="item.id">
            {{ item.productName }} × {{ item.quantity }}，¥{{ formatPrice(item.lineAmount) }}
          </p>
          <p>当前合计：¥{{ formatPrice(cart.checkedAmount) }}，提交时按最新价格结算。</p>
          <label for="checkout-address">本次收货地址</label>
          <select id="checkout-address" v-model="addressId" :disabled="busy" required>
            <option disabled value="">请选择收货地址</option>
            <option v-for="address in addresses" :key="address.id" :value="address.id">
              {{ address.isDefault ? '默认：' : '' }}{{ address.receiverName }} {{ address.receiverPhone }}
              {{ address.province }}{{ address.city }}{{ address.district }}{{ address.detailAddress }}
            </option>
          </select>
          <p v-if="addresses.length === 0">请先在“收货地址”页面新增地址，返回后点击重新选择地址。</p>
          <button type="button" @click="openCheckout" :disabled="busy">重新选择地址</button>
          <p>本次地址会保存到订单，之后修改或删除地址不会影响这笔订单。</p>
          <button type="submit" :disabled="busy || !cart.checkoutReady || !addressId">
            {{ mutating ? '处理中…' : '提交订单' }}
          </button>
        </form>
        <p>已勾选 {{ cart.checkedItemCount }} 种商品，可购买 {{ cart.checkedQuantity }} 件。</p>
        <p>可购买金额：¥{{ formatPrice(cart.checkedAmount) }}</p>
        <p v-if="cart.invalidCheckedCount > 0" role="alert">
          已勾选商品中有 {{ cart.invalidCheckedCount }} 项不可购买，请调整数量或取消勾选。
        </p>
        <p>加入购物车不预留库存，最终价格和库存以提交订单时的检查结果为准。</p>
      </div>
    </template>
  </section>
</template>

<style scoped>
.cart-panel {
  display: grid;
  gap: 16px;
  margin: 16px 0;
}

.cart-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.cart-heading h2 {
  margin-bottom: 0;
}

.cart-check {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cart-table-scroll {
  width: 100%;
  overflow-x: auto;
}

table {
  min-width: 980px;
}

th,
td {
  white-space: nowrap;
}

.cart-quantity {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.cart-quantity input {
  width: 84px;
}

.cart-summary {
  display: grid;
  gap: 6px;
}
</style>
