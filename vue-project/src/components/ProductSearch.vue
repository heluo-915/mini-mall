<script>
export default {
  props: {
    keyword: {
      type: String,
      default: ''
    },
    loading: Boolean,
    categories: {
      type: Array,
      default: () => []
    },
    selectedCategoryId: {
      type: Number,
      default: null
    }
  },
  emits: ['update:keyword', 'search', 'category-change']
}
</script>

<template>
  <form class="product-search" @submit.prevent="$emit('search')">
    <select aria-label="商品分类" :value="selectedCategoryId ?? ''" :disabled="loading" @change="$emit(
      'category-change',
      $event.target.value === '' ? null : Number($event.target.value)
    )">
      <option value="">全部分类</option>

      <option v-for="category in categories" :key="category.id" :value="category.id">
        {{ category.name }}
      </option>
    </select>
    <input aria-label="搜索商品名称" :value="keyword" @input="$emit('update:keyword', $event.target.value)" placeholder="请输入商品名称"
      :disabled="loading" />

    <button type="submit" :disabled="loading">
      {{ loading ? '加载中…' : '搜索商品' }}
    </button>
  </form>
</template>