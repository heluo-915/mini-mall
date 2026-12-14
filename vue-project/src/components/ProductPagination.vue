<script>
export default {
  props: {
    pageNum: Number,
    pageSize: Number,
    total: Number,
    loading: Boolean
  },
  emits: ['prev', 'next', 'page-size-change'],
  computed: {
    // 根据总记录数和每页数量计算总页数
    totalPages() {
      return Math.ceil(this.total / this.pageSize)
    }
  }
}
</script>

<template>
  <div class="pagination">
    <label>
      每页显示：
      <select
        :value="pageSize"
        :disabled="loading"
        @change="$emit('page-size-change', Number($event.target.value))"
      >
                <option :value="2">2条</option>
        <option :value="4">4条</option>
        <option :value="8">8条</option>
      </select>
    </label>

    <p>
      当前第{{ pageNum }}页，共{{ totalPages }}页，
      每页{{ pageSize }}条，共{{ total }}件商品
    </p>

    <button
      @click="$emit('prev')"
      :disabled="loading || pageNum <= 1"
    >
      上一页
    </button>

    <button
      @click="$emit('next')"
      :disabled="loading || pageNum >= totalPages"
    >
      下一页
    </button>
  </div>
</template>
