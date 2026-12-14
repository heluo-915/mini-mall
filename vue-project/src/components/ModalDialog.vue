<script>
export default {
  props: {
    title: { type: String, required: true },
    busy: Boolean,
    open: { type: Boolean, default: true }
  },
  emits: ['close'],
  // 弹窗挂载后按open属性同步原生dialog的显示状态
  mounted() {
    this.syncOpen()
  },
  watch: {
    // 显示属性变化时同步原生dialog的打开或关闭
    open() { this.syncOpen() }
  },
  // 组件卸载前关闭原生dialog，释放模态状态
  beforeUnmount() {
    this.$refs.dialog.close()
  },
  methods: {
    // 根据open属性打开或关闭原生模态弹窗
    syncOpen() {
      const dialog = this.$refs.dialog
      if (!dialog) return
      if (this.open && !dialog.open) dialog.showModal()
      else if (!this.open && dialog.open) dialog.close()
    },
    // 无业务请求进行时向父组件发出关闭事件
    requestClose() {
      if (!this.busy) this.$emit('close')
    }
  }
}
</script>

<template>
  <dialog ref="dialog" class="mall-dialog" :aria-label="title" @cancel.prevent="requestClose" @click.self="requestClose">
    <div class="dialog-content"><slot /></div>
  </dialog>
</template>
