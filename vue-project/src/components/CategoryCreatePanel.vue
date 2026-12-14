<script>
export default {
  props: {
    loading: Boolean,
    categories: {
      type: Array,
      default: () => []
    },
    message: {
      type: String,
      default: ''
    }
  },
  emits: ['create', 'delete'],
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      name: ''
    }
  },
  methods: {
    // 清空新增分类输入框，供新增成功后继续填写
    resetForm() {
      this.name = ''
    }
  }
}
</script>

<template>
  <section>
    <h2>分类管理</h2>

    <form @submit.prevent="$emit('create', name)">
      <label>
        分类名称：
        <input v-model="name" :disabled="loading" />
      </label>

      <button type="submit" :disabled="loading">
        {{ loading ? '提交中…' : '新增分类' }}
      </button>
    </form>

    <ul v-if="categories.length">
      <li v-for="category in categories" :key="category.id" class="category-row">
        <span>{{ category.name }}</span>
        <button type="button" :disabled="loading" @click="$emit('delete', category)">删除</button>
      </li>
    </ul>
    <p v-if="message" role="status">{{ message }}</p>
  </section>
</template>

<style scoped>
.category-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding-block: 0.25rem;
}
</style>