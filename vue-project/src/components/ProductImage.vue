<script>
export default {
  props: {
    imageUrl: {
      type: String,
      default: null
    },
    name: {
      type: String,
      default: '商品'
    },
    large: Boolean
  },
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      failed: false
    }
  },
  computed: {
    // 仅为受支持的商品图片路径生成同源API访问地址
    src() {
      if (!this.imageUrl?.startsWith('/uploads/products/')) return ''
      return '/api' + this.imageUrl
    }
  },
  watch: {
    // 商品图片地址变化后清除加载失败标记，允许重新加载
    imageUrl() {
      this.failed = false
    }
  }
}
</script>

<template>
  <div class="product-image" :class="{ 'product-image-large': large }">
    <img
      v-if="src && !failed"
      :src="src"
      :alt="name"
      loading="lazy"
      @error="failed = true"
    />
    <div v-else class="image-placeholder">
      <svg viewBox="0 0 80 80" fill="none" aria-hidden="true"><path d="M18 27L40 15L62 27V53L40 66L18 53V27Z" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/><path d="M18 27L40 40L62 27M40 40V66M29 21L51 34V45" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/><path d="M54 13H66M60 7V19" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>
      <span>{{ failed ? '图片暂不可用' : '商品图片待上传' }}</span>
    </div>
  </div>
</template>

<style scoped>
.product-image {
  display: grid;
  place-items: center;
  width: 72px;
  height: 72px;
  max-width: 100%;
  min-width: 0;
  min-height: 0;
}

.product-image-large {
  width: 240px;
  height: 240px;
  margin: 12px 0;
}

.product-image img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center;
  min-width: 0;
  min-height: 0;
  max-width: 100%;
  max-height: 100%;
}

.product-image span {
  font-size: 13px;
}
</style>
