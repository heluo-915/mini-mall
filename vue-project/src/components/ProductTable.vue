<script>
import ProductImage from './ProductImage.vue'

export default {
    components: { ProductImage },
    props: {
        products: {
            type: Array,
            default: () => []
        },
        error: {
            type: String,
            default: ''
        },
        categories: {
            type: Array,
            default: () => []
        },
        isAdmin: Boolean,
        loading: Boolean,
        detailLoading: Boolean,
        editLoading: Boolean,
        statusLoading: Boolean
    },
    emits: [
        'view-detail',
        'edit-product',
        'change-status'
    ],
    methods: {
        // 将金额格式化为保留两位小数的展示文本
        formatPrice(price) {
            return Number(price).toFixed(2)
        },
        // 根据商品分类编号查找分类名称，处理未分类或未知分类
        getCategoryName(categoryId) {
            if (categoryId == null) return '未分类'

            const category = this.categories.find(
                item => item.id === categoryId
            )

            return category ? category.name : '未知分类'
        }
    }
}
</script>

<template>
  <div v-if="!loading && !error && products.length > 0" class="product-grid">
    <article v-for="product in products" :key="product.id" class="product-card">
      <div class="product-card-visual">
        <button class="product-photo-button" :aria-label="'查看' + product.name + '详情'" @click="$emit('view-detail', product.id)" :disabled="detailLoading">
          <ProductImage :image-url="product.imageUrl" :name="product.name" />
        </button>
        <span class="product-card-badge" :class="{ unavailable: product.status !== 1 }">{{ product.status === 1 ? '在售商品' : '暂时下架' }}</span>
        <span class="product-card-id">#{{ product.id }}</span>
      </div>
      <div class="product-card-info">
        <p class="product-card-category">{{ getCategoryName(product.categoryId) }}</p>
        <h3>{{ product.name }}</h3>
        <div class="product-card-meta"><p class="product-card-price"><span>¥</span>{{ formatPrice(product.price) }}</p><span class="product-card-stock">库存 {{ product.stock }} 件</span></div>
        <div class="product-card-actions">
          <button class="product-detail-button" @click="$emit('view-detail', product.id)" :disabled="detailLoading">查看详情 <span aria-hidden="true">↗</span></button>
          <template v-if="isAdmin"><button @click="$emit('edit-product', product)" :disabled="editLoading">编辑</button><button @click="$emit('change-status', product)" :disabled="statusLoading || loading || detailLoading">{{ product.status === 1 ? '下架' : '上架' }}</button></template>
        </div>
      </div>
    </article>
  </div>
</template>
