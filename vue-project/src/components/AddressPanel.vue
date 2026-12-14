<script>
import {
  getAddresses,
  createAddress,
  updateAddress,
  setDefaultAddress,
  deleteAddress
} from '../api/addresses.js'

// 创建一份空白收货地址表单
function emptyForm() {
  return {
    receiverName: '',
    receiverPhone: '',
    province: '',
    city: '',
    district: '',
    detailAddress: '',
    isDefault: false
  }
}

export default {
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      addresses: [],
      loading: false,
      saving: false,
      mutating: false,
      listError: '',
      formError: '',
      message: '',
      formVisible: false,
      editingId: null,
      form: emptyForm()
    }
  },
  computed: {
    // 汇总当前请求状态，判断是否需要禁用重复操作
    busy() {
      return this.loading || this.saving || this.mutating
    }
  },
  // 组件挂载后加载首次展示所需的数据
  mounted() {
    this.loadAddresses()
  },
  methods: {
    // 加载当前用户的地址列表并处理加载状态及错误
    async loadAddresses() {
      if (this.loading) return
      this.loading = true
      this.listError = ''
      try {
        this.addresses = await getAddresses()
      } catch (error) {
        this.addresses = []
        this.listError = error.message || '收货地址加载失败'
      } finally {
        this.loading = false
      }
    },
    // 清空地址表单，进入新增地址状态
    startCreate() {
      if (this.busy) return
      this.form = emptyForm()
      this.editingId = null
      this.formError = ''
      this.message = ''
      this.formVisible = true
    },
    // 复制选中地址到表单，进入地址编辑状态
    startEdit(address) {
      if (this.busy) return
      this.form = {
        receiverName: address.receiverName,
        receiverPhone: address.receiverPhone,
        province: address.province,
        city: address.city,
        district: address.district,
        detailAddress: address.detailAddress,
        isDefault: address.isDefault
      }
      this.editingId = address.id
      this.formError = ''
      this.message = ''
      this.formVisible = true
    },
    // 关闭地址表单并清理表单错误
    closeForm() {
      if (this.saving) return
      this.formVisible = false
      this.editingId = null
      this.form = emptyForm()
      this.formError = ''
    },
    // 校验地址表单，按新增或编辑状态提交并刷新列表
    async save() {
      if (this.busy) return
      this.saving = true
      this.formError = ''
      this.message = ''
      try {
        const payload = { ...this.form }
        if (this.editingId === null) {
          await createAddress(payload)
        } else {
          await updateAddress(this.editingId, payload)
        }
        this.message = this.editingId === null ? '收货地址新增成功' : '收货地址修改成功'
        this.formVisible = false
        this.editingId = null
        this.form = emptyForm()
        await this.loadAddresses()
      } catch (error) {
        this.formError = error.message || '地址保存失败'
      } finally {
        this.saving = false
      }
    },
    // 将选中地址设为默认地址后刷新地址列表
    async makeDefault(address) {
      if (this.busy) return
      this.mutating = true
      this.message = ''
      this.listError = ''
      try {
        await setDefaultAddress(address.id)
        this.message = '默认地址已更新'
        await this.loadAddresses()
      } catch (error) {
        this.listError = error.message || '设置默认地址失败'
      } finally {
        this.mutating = false
      }
    },
    // 删除选中地址，并刷新剩余地址与默认标记
    async remove(address) {
      if (this.busy) return
      if (!window.confirm('确定删除这条收货地址吗？')) return
      this.mutating = true
      this.message = ''
      this.listError = ''
      try {
        await deleteAddress(address.id)
        if (this.editingId === address.id) this.closeForm()
        this.message = '收货地址已删除'
        await this.loadAddresses()
      } catch (error) {
        this.listError = error.message || '删除地址失败'
      } finally {
        this.mutating = false
      }
    }
  }
}
</script>

<template>
  <section class="address-panel">
    <div class="address-heading">
      <h2>收货地址</h2>
      <div class="address-actions">
        <button type="button" @click="startCreate" :disabled="busy">新增收货地址</button>
        <button type="button" @click="loadAddresses" :disabled="busy">
          {{ loading ? '加载中…' : '刷新地址' }}
        </button>
      </div>
    </div>

    <p v-if="message" role="status">{{ message }}</p>

    <form v-if="formVisible" class="address-form" @submit.prevent="save">
      <h3 class="address-full">{{ editingId === null ? '新增收货地址' : '编辑收货地址' }}</h3>

      <label>
        收货人
        <input v-model="form.receiverName" maxlength="50" required :disabled="busy" autocomplete="name" />
      </label>
      <label>
        手机号
        <input
          v-model="form.receiverPhone"
          type="tel"
          maxlength="11"
          pattern="1[0-9]{10}"
          title="请输入1开头的11位手机号"
          required
          :disabled="busy"
          autocomplete="tel"
        />
      </label>
      <label>
        省份
        <input v-model="form.province" maxlength="50" required :disabled="busy" autocomplete="address-level1" />
      </label>
      <label>
        城市
        <input v-model="form.city" maxlength="50" required :disabled="busy" autocomplete="address-level2" />
      </label>
      <label>
        区县
        <input v-model="form.district" maxlength="50" required :disabled="busy" autocomplete="address-level3" />
      </label>
      <label class="address-full">
        详细地址
        <input
          v-model="form.detailAddress"
          maxlength="200"
          placeholder="街道、楼栋和门牌号"
          required
          :disabled="busy"
          autocomplete="street-address"
        />
      </label>
      <label class="address-default address-full">
        <input v-model="form.isDefault" type="checkbox" :disabled="busy" />
        设为默认地址（第一条地址会自动设为默认）
      </label>
      <p v-if="formError" class="address-full" role="alert">{{ formError }}</p>
      <div class="address-actions address-full">
        <button type="submit" :disabled="busy">{{ saving ? '保存中…' : '保存地址' }}</button>
        <button type="button" @click="closeForm" :disabled="busy">取消</button>
      </div>
    </form>

    <p v-if="loading">正在加载收货地址…</p>
    <p v-else-if="listError" role="alert">{{ listError }}</p>
    <p v-else-if="addresses.length === 0">暂无收货地址，可以先新增一条。</p>
    <ul v-else class="address-list">
      <li v-for="address in addresses" :key="address.id" class="address-item">
        <div class="address-text">
          <p>
            <strong>{{ address.receiverName }}</strong>
            {{ address.receiverPhone }}
            <span v-if="address.isDefault">（默认地址）</span>
          </p>
          <p>{{ address.province }} {{ address.city }} {{ address.district }} {{ address.detailAddress }}</p>
        </div>
        <div class="address-actions">
          <button type="button" @click="startEdit(address)" :disabled="busy">编辑</button>
          <button v-if="!address.isDefault" type="button" @click="makeDefault(address)" :disabled="busy">
            设为默认
          </button>
          <button type="button" @click="remove(address)" :disabled="busy">删除</button>
        </div>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.address-panel {
  display: grid;
  gap: 16px;
  margin: 16px 0;
}

.address-heading,
.address-item {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.address-heading h2 {
  margin-bottom: 0;
}

.address-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.address-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: 12px 20px;
  width: 100%;
  max-width: 800px;
}

.address-form > label {
  display: grid;
  gap: 6px;
}

.address-form input:not([type="checkbox"]) {
  width: 100%;
  min-width: 0;
}

.address-full {
  grid-column: 1 / -1;
}

.address-form > .address-default {
  display: flex;
  align-items: center;
  gap: 8px;
}

.address-list {
  display: grid;
  gap: 20px;
  padding: 0;
  list-style: none;
}

.address-text {
  min-width: 0;
  overflow-wrap: anywhere;
}

@media (max-width: 640px) {
  .address-form {
    grid-template-columns: 1fr;
  }
}
</style>
