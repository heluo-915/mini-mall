<script>
import ProductImage from './ProductImage.vue'

export default {
    components: { ProductImage },
    props: {
        product: {
            type: Object,
            default: null
        },
        loading: Boolean,
        error: {
            type: String,
            default: ''
        },
        isLoggedIn: Boolean,
        cartLoading: Boolean,
        cartMessage: {
            type: String,
            default: ''
        },
        buyNum: Number
    },
    emits: ['close', 'update:buyNum', 'add-cart'],
    methods: {
        // 将金额格式化为保留两位小数的展示文本
        formatPrice(value) {
            return Number(value).toFixed(2)
        }
    }
}
</script>

<template>
  <section>
    <div class="section-heading"><div><p class="eyebrow">PRODUCT DETAILS</p><h2>{{ product?.name || '商品详情' }}</h2></div><button @click="$emit('close')" :disabled="loading || cartLoading">关闭详情</button></div>
    <p v-if="loading">详情加载中…</p><p v-else-if="error" role="alert">{{ error }}</p>
    <div v-else-if="product" class="product-detail-layout">
      <div><ProductImage :image-url="product.imageUrl" :name="product.name" large /></div>
      <div class="product-detail-info"><span class="helper-note">商品编号 #{{ product.id }}</span><p class="detail-price">¥{{ formatPrice(product.price) }}</p><div><span class="status-badge" :class="{ available: product.status === 1 }">{{ product.status === 1 ? '在售' : '已下架' }}</span> <span class="helper-note">库存 {{ product.stock }} 件</span></div>
        <template v-if="product.status === 1 && isLoggedIn"><div class="purchase-actions"><label>购买数量<input type="number" :value="buyNum" @input="$emit('update:buyNum', Number($event.target.value))" min="1" max="999" step="1" :disabled="cartLoading" /></label><button class="button-dark" @click="$emit('add-cart')" :disabled="cartLoading || product.stock < 1">{{ cartLoading ? '加入中…' : '加入购物车' }}</button></div><p class="detail-tip">加入购物车后，可选择多种商品一起结算。</p></template>
        <p v-else-if="product.status !== 1" class="detail-tip">商品已下架，暂不能购买。</p><p v-else class="detail-tip">请通过右上角登录账号，再将心仪商品加入购物车。</p><p v-if="cartMessage" role="status">{{ cartMessage }}</p>
      </div>
    </div>
  </section>
</template>
