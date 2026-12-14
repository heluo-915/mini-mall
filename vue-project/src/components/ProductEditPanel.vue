<script>
import ProductImage from './ProductImage.vue'
import ProductImageUploadPanel from './ProductImageUploadPanel.vue'

export default {
    components: { ProductImage, ProductImageUploadPanel },
    props: {
        product: {
            type: Object,
            required: true
        },
        loading: Boolean,
        imageUploadLoading: Boolean,
        imageUploadMessage: { type: String, default: '' },
        message: {
            type: String,
            default: ''
        },
        categories: {
            type: Array,
            default: () => []
        }
    },
    emits: ['save', 'cancel', 'upload-image'],
    // 初始化当前组件的数据、表单或界面状态
    data() {
        return {
            form: {
                name: this.product.name,
                price: this.product.price,
                categoryId: this.product.categoryId ?? null
            }
        }
    },

}
</script>

<template>
  <section>
    <div class="section-heading"><div><p class="eyebrow">PRODUCT EDITOR</p><h2>编辑商品 #{{ product.id }}</h2></div><button type="button" @click="$emit('cancel')" :disabled="loading || imageUploadLoading">关闭编辑</button></div>
    <div class="product-editor-layout">
      <div class="editor-image-area">
        <ProductImage :image-url="product.imageUrl" :name="product.name" large />
        <ProductImageUploadPanel :product="product" :loading="imageUploadLoading || loading" :message="imageUploadMessage" @upload="(id, file) => $emit('upload-image', id, file)" />
        <p class="helper-note">图片上传后立即保存；下方“保存修改”用于保存名称、价格和分类。</p>
      </div>
      <form @submit.prevent="$emit('save', { ...form })">
        <label>商品名称<input v-model="form.name" :disabled="loading || imageUploadLoading" /></label>
        <label>商品价格<input v-model.number="form.price" type="number" min="0.01" step="0.01" :disabled="loading || imageUploadLoading" /></label>
        <label>商品分类<select v-model="form.categoryId" :disabled="loading || imageUploadLoading"><option :value="null">暂不分类</option><option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option></select></label>
        <div class="editor-actions"><button type="submit" :disabled="loading || imageUploadLoading">{{ loading ? '保存中…' : '保存修改' }}</button><button type="button" @click="$emit('cancel')" :disabled="loading || imageUploadLoading">取消编辑</button></div>
        <p v-if="message" role="status">{{ message }}</p>
      </form>
    </div>
  </section>
</template>
