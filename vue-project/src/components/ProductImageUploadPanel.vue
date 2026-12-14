<script>
export default {
  props: {
    product: {
      type: Object,
      required: true
    },
    loading: Boolean,
    message: {
      type: String,
      default: ''
    }
  },
  emits: ['upload'],
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      file: null,
      previewUrl: '',
      error: ''
    }
  },
  watch: {
    // 切换商品时清空旧文件选择和图片预览
    'product.id'() {
      this.resetFile()
    },
    // 商品主图更新后清空待上传文件和预览
    'product.imageUrl'() {
      this.resetFile()
    }
  },
  // 组件卸载前释放图片预览地址
  beforeUnmount() {
    this.clearPreview()
  },
  methods: {
    // 释放本地图片预览地址，避免重复选择造成资源占用
    clearPreview() {
      if (this.previewUrl) URL.revokeObjectURL(this.previewUrl)
      this.previewUrl = ''
    },
    // 清空选中文件、预览和错误，并重置文件输入框
    resetFile() {
      this.clearPreview()
      this.file = null
      this.error = ''
      if (this.$refs.fileInput) this.$refs.fileInput.value = ''
    },
    // 检查文件大小与空文件，记录选中文件并生成预览
    selectFile(event) {
      const file = event.target.files?.[0]
      this.resetFile()
      if (!file) return

      if (file.size === 0 || file.size > 2 * 1024 * 1024) {
        this.error = '请选择非空且不超过2MB的图片'
        event.target.value = ''
        return
      }

      this.file = file
      this.previewUrl = URL.createObjectURL(file)
    },
    // 检查已选文件后发出商品编号和图片上传事件
    submit() {
      if (this.loading) return
      if (!this.file) {
        this.error = '请选择商品图片'
        return
      }
      this.error = ''
      this.$emit('upload', this.product.id, this.file)
    }
  }
}
</script>

<template>
  <div class="image-upload">
    <h3>上传或替换主图</h3>
    <p>支持 JPEG、PNG，文件不超过2MB，宽高均不超过4096像素。</p>
    <form @submit.prevent="submit">
      <label>
        选择图片：
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png"
          :disabled="loading"
          @change="selectFile"
        />
      </label>
      <img v-if="previewUrl" class="image-preview" :src="previewUrl" alt="待上传图片预览" />
      <button type="submit" :disabled="loading || !file">
        {{ loading ? '上传中…' : '上传图片' }}
      </button>
    </form>
    <p v-if="error" role="alert">{{ error }}</p>
    <p v-if="message" role="status">{{ message }}</p>
  </div>
</template>

<style scoped>
.image-upload {
  display: grid;
  gap: 12px;
  margin: 20px 0;
}

.image-upload label {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.image-preview {
  width: 160px;
  height: 160px;
  max-width: 100%;
  object-fit: contain;
}
</style>
