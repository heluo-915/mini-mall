<script>
export default {
  props: {
    loading: Boolean,
    message: { type: String, default: '' },
    categories: { type: Array, default: () => [] },
    createdProduct: { type: Object, default: null },
    candidates: { type: Array, default: () => [] },
    uploadLoading: Boolean,
    uploadMessage: { type: String, default: '' }
  },
  emits: ['create', 'upload-image', 'refresh-candidates', 'finish'],
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      form: { name: '', price: 0.01, stock: 0, categoryId: null },
      file: null, previewUrl: '', imageError: '', selectedProductId: '', uploadedProductId: null
    }
  },
  computed: {
    // 汇总当前请求状态，判断是否需要禁用重复操作
    busy() { return this.loading || this.uploadLoading },
    // 按用户选择的编号找到待上传主图的商品
    selectedProduct() { return this.candidates.find(product => product.id === this.selectedProductId) }
  },
  // 组件卸载前释放新增商品的图片预览并清空选图状态
  beforeUnmount() { this.clearFile() },
  methods: {
    // 释放图片预览地址，并清空选中文件和图片错误
    clearFile() {
      if (this.previewUrl) URL.revokeObjectURL(this.previewUrl)
      this.previewUrl = ''
      this.file = null
      this.imageError = ''
      if (this.$refs.imageInput) this.$refs.imageInput.value = ''
    },
    // 检查选中图片的格式与大小，并生成本地预览
    selectImage(event) {
      const file = event.target.files?.[0]
      this.clearFile()
      if (!file) return
      if (!['image/jpeg', 'image/png'].includes(file.type) || file.size < 1 || file.size > 2 * 1024 * 1024) {
        this.imageError = '请选择不超过2MB的 JPEG 或 PNG 图片'
        return
      }
      this.file = file
      this.previewUrl = URL.createObjectURL(file)
    },
    // 在未提交且尚未创建商品时向父组件发送新增信息
    submit() {
      if (!this.busy && !this.createdProduct && !this.imageError) this.$emit('create', { ...this.form })
    },
    // 确认商品与图片均已选择后，通知父组件上传主图
    upload() {
      if (this.busy || !this.file || !this.selectedProduct || this.uploadedProductId) return
      this.$emit('upload-image', this.selectedProduct.id, this.file)
    },
    // 记录主图已上传的商品编号并清除本地选图状态
    imageUploaded(id) {
      this.uploadedProductId = id
      this.clearFile()
    },
    // 恢复新增商品的空表单，并清理图片与商品确认状态
    resetForm() {
      this.form = { name: '', price: 0.01, stock: 0, categoryId: null }
      this.selectedProductId = ''
      this.uploadedProductId = null
      this.clearFile()
    }
  }
}
</script>

<template>
  <section>
    <div class="section-heading"><div><h2>新增商品</h2><p>{{ createdProduct ? '商品已新增，继续完成主图设置。' : '填写商品信息，也可以先选好商品主图。' }}</p><span class="create-step">{{ createdProduct ? '02 / 设置主图' : '01 / 商品信息' }}</span></div></div>
    <form @submit.prevent="submit">
      <label>商品名称<input v-model="form.name" maxlength="100" required :disabled="busy || !!createdProduct" /></label>
      <div class="create-field-row"><label>商品价格<input v-model.number="form.price" type="number" min="0.01" step="0.01" required :disabled="busy || !!createdProduct" /></label><label>商品库存<input v-model.number="form.stock" type="number" min="0" step="1" required :disabled="busy || !!createdProduct" /></label></div>
      <label>商品分类<select v-model="form.categoryId" :disabled="busy || !!createdProduct"><option :value="null">暂不分类</option><option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option></select></label>
      <div class="create-image-picker">
        <div><h3>商品主图 <span class="helper-note">（可选）</span></h3><p class="helper-note">JPEG / PNG，不超过2MB，宽高不超过4096像素。</p></div>
        <label>选择商品图片<input ref="imageInput" type="file" accept="image/jpeg,image/png" :disabled="busy || !!uploadedProductId" @change="selectImage" /></label>
        <div v-if="previewUrl" class="create-image-preview"><img :src="previewUrl" alt="新增商品主图预览" /><button type="button" @click="clearFile" :disabled="busy">移除图片</button></div>
        <p v-if="imageError" role="alert">{{ imageError }}</p>
      </div>
      <button v-if="!createdProduct" type="submit" :disabled="busy || !!imageError">{{ loading ? '新增中…' : '新增商品' }}</button>
    </form>
    <p v-if="message" class="create-feedback" role="status">{{ message }}</p>
    <div v-if="createdProduct" class="create-upload-step">
      <template v-if="!uploadedProductId">
        <label>确认需要上传主图的商品<select v-model="selectedProductId" :disabled="busy"><option disabled value="">请选择刚新增的商品</option><option v-for="product in candidates" :key="product.id" :value="product.id">#{{ product.id }} · {{ product.name }} · ¥{{ Number(product.price).toFixed(2) }} · 库存{{ product.stock }}</option></select></label>
        <p class="helper-note">请核对商品编号；同名商品会分别列出。</p>
        <div class="editor-actions"><button type="button" class="button-dark" @click="upload" :disabled="busy || !file || !selectedProduct">{{ uploadLoading ? '上传中…' : '确认商品并上传图片' }}</button><button type="button" @click="$emit('refresh-candidates')" :disabled="busy">刷新待确认商品</button></div>
      </template>
      <p v-else class="helper-note">已为商品 #{{ uploadedProductId }} 保存主图。</p>
      <p v-if="uploadMessage" role="status">{{ uploadMessage }}</p>
      <button type="button" @click="$emit('finish')" :disabled="busy">{{ uploadedProductId ? '完成，继续新增' : '暂不上传，继续新增' }}</button>
    </div>
  </section>
</template>
