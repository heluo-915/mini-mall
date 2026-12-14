<script>
import OrderPanel from './components/OrderPanel.vue'
import ModalDialog from './components/ModalDialog.vue'
import LoginPanel from './components/LoginPanel.vue'
import RegisterPanel from './components/RegisterPanel.vue'
import MyOrdersPanel from './components/MyOrdersPanel.vue'
import ProductTable from './components/ProductTable.vue'
import ProductEditPanel from './components/ProductEditPanel.vue'
import ProductCreatePanel from './components/ProductCreatePanel.vue'
import ProductPagination from './components/ProductPagination.vue'
import ProductSearch from './components/ProductSearch.vue'
import ProductDetailPanel from './components/ProductDetailPanel.vue'
import CategoryCreatePanel from './components/CategoryCreatePanel.vue'
import AddressPanel from './components/AddressPanel.vue'
import CartPanel from './components/CartPanel.vue'
import AdminRefundPanel from './components/AdminRefundPanel.vue'
import AdminOrdersPanel from './components/AdminOrdersPanel.vue'
import { addCartItem } from './api/cart.js'
import {
  getProduct,
  getProducts,
  createProduct as createProductApi,
  updateProduct,
  updateProductStatus,
  uploadProductImage as uploadProductImageApi
} from './api/products.js'
import { getCategories, createCategory as createCategoryApi, deleteCategory as deleteCategoryApi } from './api/categories.js'
export default {
  components: {
    ModalDialog,
    OrderPanel,
    LoginPanel,
    RegisterPanel,
    MyOrdersPanel,
    ProductTable,
    ProductEditPanel,
    ProductCreatePanel,
    ProductPagination,
    ProductSearch,
    ProductDetailPanel,
    CategoryCreatePanel,
    AddressPanel,
    CartPanel,
    AdminRefundPanel,
    AdminOrdersPanel
  },
  computed: {
    // 汇总登录和注册请求状态，防止账户弹窗在请求中被误关闭
    accountBusy() { return this.loginBusy || this.registerBusy },
    // 根据当前导航分区返回页面标题
    viewTitle() {
      return { products: '发现好物，轻松选购', cart: '你的购物车', orders: '我的订单', addresses: '收货地址', manage: '商品与分类', adminOrders: '订单管理', refunds: '售后审核' }[this.activeView]
    },
    // 根据当前导航分区返回页面说明
    viewDescription() {
      return { products: '从日常所需开始，找到适合你的那一件。', cart: '确认商品与数量，选择地址后一起结算。', orders: '查看订单进度，管理支付与退款。', addresses: '管理常用地址，让每次下单更轻松。', manage: '新增商品与分类，商品编辑和上下架请前往商品浏览。', adminOrders: '按买家、订单编号和状态查找订单。', refunds: '查看退款申请，处理审核与退款。' }[this.activeView]
    },
    // 根据当前用户角色判断是否显示管理员入口
    isAdmin() {
      return this.currentUser?.role === 'ADMIN'
    }
  },
  // 初始化当前组件的数据、表单或界面状态
  data() {
    return {
      activeView: 'products',
      accountOpen: false,
      loginBusy: false,
      registerBusy: false,
      accountTab: 'login',
      message: "尚未加载商品 ",
      products: [],
      keyword: '',
      pageNum: 1,
      pageSize: window.matchMedia('(max-width: 850px)').matches ? 2 : 4,
      total: 0,
      loading: false,
      error: '',
      detailProduct: null,
      detailLoading: false,
      detailError: '',
      imageUploadLoading: false,
      imageUploadMessage: '',
      createLoading: false,
      createMessage: '',
      createdProductInfo: null,
      createdProductCandidates: [],
      createImageLoading: false,
      createImageMessage: '',
      statusLoading: false,
      statusMessage: '',
      buyNum: 1,
      cartAdding: false,
      cartMessage: '',
      orderMessage: '',
      createdOrderNo: '',
      currentUser: null,
      editProduct: null,
      editLoading: false,
      editMessage: '',
      categories: [],
      categoryError: '',
      categoryCreateLoading: false,
      categoryCreateMessage: '',
      selectedCategoryId: null,
    }
  },
  // 页面挂载后加载商品列表和分类列表
  mounted() {
    this.loadProducts()
    this.loadCategories()
  },

  methods: {
    // 打开账户弹窗，或在允许关闭时收起弹窗
    toggleAccount() {
      if (this.accountOpen) this.closeAccount()
      else this.accountOpen = true
    },
    // 没有登录或注册请求进行时关闭账户弹窗
    closeAccount() {
      if (!this.accountBusy) this.accountOpen = false
    },
    // 切换商城分区，并将内容区滚动回顶部
    async navigate(view) {
      this.activeView = view
      await this.$nextTick()
      this.$refs.workspace?.scrollTo({ top: 0, behavior: 'instant' })
    },
    // 请求当前筛选页的商品，更新列表、总数和加载提示
    async loadProducts() {
      this.message = '加载中…'
      this.loading = true
      this.error = ''
      try {
        const data = await getProducts({
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          keyword: this.keyword,
          categoryId: this.selectedCategoryId
        })

        this.products = data.records
        this.total = data.total
        this.message = '加载成功，共有' + this.total + '件商品'
      } catch (error) {
        this.error = '商品加载失败，请稍后重试'
        this.message = ''
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    // 切换到上一页并重新加载当前列表
    prevPage() {
      if (this.pageNum > 1) {
        this.pageNum--
        this.loadProducts()
        this.$refs.workspace?.scrollTo({ top: 0, behavior: 'instant' })
      }
    },

    // 切换到下一页并重新加载当前列表
    nextPage() {
      if (this.pageNum * this.pageSize < this.total) {
        this.pageNum++
        this.loadProducts()
        this.$refs.workspace?.scrollTo({ top: 0, behavior: 'instant' })
      }
    },
    // 将页码重置为第一页，再按当前条件查询商品
    async searchProducts() {
      this.pageNum = 1
      await this.loadProducts()
    },
    // 清理旧详情状态，加载指定商品并显示详情弹窗
    async showDetail(id) {
      this.buyNum = 1
      this.detailLoading = true
      this.detailError = ''
      this.imageUploadMessage = ''
      this.cartMessage = ''
      this.detailProduct = null

      try {
        this.detailProduct = await getProduct(id)

      } catch (error) {
        this.detailError = '商品详情加载失败'
        console.error(error)
      } finally {
        this.detailLoading = false
      }
    },
    // 没有详情或加购请求时关闭商品详情弹窗
    closeDetail() {
      if (this.detailLoading || this.cartAdding) return
      this.detailProduct = null
      this.detailError = ''
    },
    // 在编辑中上传主图，更新列表及编辑预览并刷新购物车
    async uploadProductImage(productId, file) {
      if (!this.isAdmin || this.imageUploadLoading || this.editLoading || this.editProduct?.id !== productId) return

      const userId = this.currentUser.id
      this.imageUploadLoading = true
      this.imageUploadMessage = ''

      try {
        const data = await uploadProductImageApi(productId, file)
        this.products = this.products.map(product =>
          product.id === productId ? { ...product, imageUrl: data.imageUrl } : product
        )
        await this.$refs.cartPanel?.refreshCart()

        if (this.detailProduct?.id === productId) this.detailProduct = { ...this.detailProduct, imageUrl: data.imageUrl }
        if (this.currentUser?.id === userId && this.editProduct?.id === productId) {
          this.editProduct.imageUrl = data.imageUrl
          this.imageUploadMessage = '商品图片上传成功'
        }
      } catch (error) {
        if (this.currentUser?.id === userId && this.editProduct?.id === productId) {
          this.imageUploadMessage = error.message || '图片上传失败'
        }
        console.error(error)
      } finally {
        this.imageUploadLoading = false
      }
    },
    // 提交新增商品，成功后保留信息并查询待确认的图片上传目标
    async createProduct(form) {
      if (this.createLoading || this.createdProductInfo || !this.isAdmin) return
      const userId = this.currentUser.id
      this.createLoading = true
      this.createMessage = ''
      try {
        await createProductApi(form)
        if (this.currentUser?.id !== userId) return
        this.createdProductInfo = { ...form }
        this.createMessage = '商品已新增，可在下方确认商品并上传主图。'
        await this.refreshCreatedProducts()
        await this.searchProducts()
      } catch (error) {
        if (this.currentUser?.id === userId) this.createMessage = error.message || '新增商品失败'
      } finally {
        this.createLoading = false
      }
    },
    // 按新增信息查询匹配商品，供用户确认图片上传目标而非猜测编号
    async refreshCreatedProducts() {
      if (!this.createdProductInfo) return
      const info = this.createdProductInfo
      const userId = this.currentUser?.id
      this.createImageMessage = ''
      try {
        const result = await getProducts({ pageNum: 1, pageSize: 100, keyword: info.name })
        if (this.createdProductInfo !== info || this.currentUser?.id !== userId) return
        this.createdProductCandidates = result.records.filter(product =>
          product.name === info.name && Number(product.price) === Number(info.price) &&
          Number(product.stock) === Number(info.stock) && (product.categoryId ?? null) === (info.categoryId ?? null))
        if (!this.createdProductCandidates.length) this.createImageMessage = '商品已新增，但暂未查询到匹配记录，请刷新待确认商品。'
      } catch {
        if (this.currentUser?.id === userId) this.createImageMessage = '商品已新增，待确认商品加载失败，请刷新列表；无需重复新增。'
      }
    },
    // 向已确认的商品上传新图，成功更新预览，失败保留可重试状态
    async uploadCreatedProductImage(productId, file) {
      if (!this.isAdmin || this.createImageLoading || !this.createdProductInfo ||
          !this.createdProductCandidates.some(product => product.id === productId)) return
      const userId = this.currentUser.id
      const info = this.createdProductInfo
      this.createImageLoading = true
      this.createImageMessage = ''
      try {
        const result = await uploadProductImageApi(productId, file)
        if (this.currentUser?.id !== userId || this.createdProductInfo !== info) return
        this.products = this.products.map(product => product.id === productId ? { ...product, imageUrl: result.imageUrl } : product)
        this.createdProductCandidates = this.createdProductCandidates.map(product => product.id === productId ? { ...product, imageUrl: result.imageUrl } : product)
        this.createImageMessage = '商品主图上传成功'
        this.$refs.productCreatePanel?.imageUploaded(productId)
      } catch (error) {
        if (this.currentUser?.id === userId && this.createdProductInfo === info) this.createImageMessage = error.message || '图片上传失败，可重试，无需再次新增商品'
      } finally {
        this.createImageLoading = false
      }
    },
    // 结束本次新增流程并清空表单及图片上传状态
    finishProductCreate() {
      if (this.createLoading || this.createImageLoading) return
      this.createdProductInfo = null
      this.createdProductCandidates = []
      this.createMessage = ''
      this.createImageMessage = ''
      this.$refs.productCreatePanel?.resetForm()
    },
    // 切换商品上下架状态，并同步列表、购物车及已打开详情
    async changeStatus(product) {
      if (this.statusLoading) return

      const targetStatus = product.status === 1 ? 0 : 1
      this.statusLoading = true
      this.statusMessage = ''

      try {
        await updateProductStatus(product.id, targetStatus)
        await this.$refs.cartPanel?.refreshCart()

        this.statusMessage = targetStatus === 1
          ? '上架成功'
          : '下架成功'

        await this.loadProducts()

        if (this.detailProduct?.id === product.id) {
          await this.showDetail(product.id)
        }
      } catch (error) {
        this.statusMessage = error.message || '状态修改失败'
        console.error(error)
      } finally {
        this.statusLoading = false
      }
    },
    // 检查登录和数量，提交加购后刷新购物车及操作提示
    async addToCart() {
      if (!this.currentUser) {
        this.cartMessage = '请先登录后加入购物车'
        return
      }
      if (this.cartAdding || !this.detailProduct) return
      if (!Number.isInteger(this.buyNum) || this.buyNum < 1 || this.buyNum > 999) {
        this.cartMessage = '购物车数量须为1到999的整数'
        return
      }

      const userId = this.currentUser.id
      const productId = this.detailProduct.id
      this.cartAdding = true
      this.cartMessage = ''
      try {
        await addCartItem(productId, this.buyNum)
        if (this.currentUser?.id !== userId) return
        if (this.detailProduct?.id === productId) this.cartMessage = '已加入购物车'
        await this.$refs.cartPanel?.refreshCart()
      } catch (error) {
        if (this.currentUser?.id === userId && this.detailProduct?.id === productId) {
          this.cartMessage = error.message || '加入购物车失败'
        }
      } finally {
        this.cartAdding = false
      }
    },
    // 接收结算产生的订单号，切换订单区并刷新相关展示
    async handleCartOrderCreated(orderNo) {
      this.activeView = 'orders'
      this.createdOrderNo = orderNo
      await this.$nextTick()
      await this.$refs.orderPanel?.showOrder(orderNo)
      this.orderMessage = '下单成功'
      await this.$refs.myOrdersPanel?.refreshOrders()
      await this.loadProducts()
      if (this.detailProduct) await this.showDetail(this.detailProduct.id)
    },

    // 退款状态变化后刷新商品、本人订单和购物车
    async handleRefundChanged() {
      await this.loadProducts()
      await this.$refs.myOrdersPanel?.refreshOrders()
      await this.$refs.cartPanel?.refreshCart()
      if (this.detailProduct) await this.showDetail(this.detailProduct.id)
    },
    // 管理员审核后刷新商品库存及相关订单展示
    async handleRefundReviewed() {
      await this.handleRefundChanged()
      await this.$refs.adminOrdersPanel?.refreshOrders()
      if (this.$refs.orderPanel?.orderDetail) await this.$refs.orderPanel.queryOrder()
    },
    // 支付结果变化后刷新本人订单列表
    async handlePaymentChanged() {
      await this.$refs.myOrdersPanel?.refreshOrders()
    },
    // 订单取消后刷新商品库存、购物车和本人订单列表
    async handleOrderCancelled(productId) {
      await this.loadProducts()

      if (
        this.detailProduct &&
        (Array.isArray(productId) ? productId.includes(this.detailProduct.id) : this.detailProduct.id === productId)
      ) {
        await this.showDetail(this.detailProduct.id)
      }
      await this.$refs.myOrdersPanel?.refreshOrders()
      await this.$refs.cartPanel?.refreshCart()
    },
    // 修改每页商品数量，回到第一页并重新查询
    changePageSize(size) {
      this.pageSize = size
      this.pageNum = 1
      this.loadProducts()
    },
    // 同步登录用户，切换账号时清理旧账号的页面状态
    handleUserChanged(user) {
      const oldUserId = this.currentUser?.id ?? null
      const newUserId = user?.id ?? null

      if (oldUserId !== newUserId) {
        this.statusMessage = ''
        this.createdOrderNo = ''
        this.orderMessage = ''
        this.buyNum = 1
        this.editProduct = null
        this.editMessage = ''
        this.createMessage = ''
        this.createdProductInfo = null
        this.createdProductCandidates = []
        this.createImageMessage = ''
        this.categoryCreateMessage = ''
        this.imageUploadMessage = ''
        this.cartMessage = ''
      }

      this.currentUser = user
      if (user) this.accountOpen = false
      if (!user || (user.role !== 'ADMIN' && ['manage', 'adminOrders', 'refunds'].includes(this.activeView))) this.activeView = 'products'
    },
    // 切换订单分区并打开选中订单的查询详情
    async handleOrderSelected(orderNo) {
      this.activeView = 'orders'
      await this.$nextTick()
      await this.$refs.orderPanel?.showOrder(orderNo)
      this.$refs.orderPanel?.$el?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    },
    // 复制选中商品数据，打开编辑弹窗并清空旧提示
    async startEdit(product) {
      if (this.editLoading || this.imageUploadLoading) return
      this.editProduct = { ...product }
      this.editMessage = ''
      this.imageUploadMessage = ''
    },
    // 没有保存或上传请求时关闭编辑弹窗
    closeEdit() {
      if (this.editLoading || this.imageUploadLoading) return

      this.editProduct = null
      this.editMessage = ''
    },
    // 保存商品文字信息，并刷新列表、购物车及相关详情
    async saveEdit(form) {
      if (this.editLoading || this.imageUploadLoading || !this.editProduct) return

      this.editLoading = true
      this.editMessage = ''

      const productId = this.editProduct.id

      try {
        await updateProduct(productId, form)
        await this.$refs.cartPanel?.refreshCart()

        this.editMessage = '商品修改成功'

        await this.loadProducts()

        if (this.detailProduct?.id === productId) {
          await this.showDetail(productId)
        }
      } catch (error) {
        this.editMessage = error.message || '修改失败，请查询商品确认结果'
        console.error(error)
      } finally {
        this.editLoading = false
      }
    },
    // 新增商品分类，成功后清空分类表单并刷新分类列表
    async createCategory(name) {
      if (this.categoryCreateLoading || !this.isAdmin) return

      const userId = this.currentUser.id
      this.categoryCreateLoading = true
      this.categoryCreateMessage = ''

      try {
        await createCategoryApi(name)

        if (this.currentUser?.id !== userId) return

        this.categoryCreateMessage = '分类新增成功'
        this.$refs.categoryCreatePanel?.resetForm()
        await this.loadCategories()

        if (this.currentUser?.id === userId && this.categoryError) {
          this.categoryCreateMessage = '分类新增成功，但分类列表刷新失败，请刷新页面'
        }
      } catch (error) {
        if (this.currentUser?.id === userId) {
          this.categoryCreateMessage = error.message || '新增分类失败'
        }
        console.error(error)
      } finally {
        this.categoryCreateLoading = false
      }
    },
    async deleteCategory(category) {
      if (this.categoryCreateLoading || !this.isAdmin) return
      if (!window.confirm(`确定删除分类“${category.name}”吗？`)) return

      const userId = this.currentUser.id
      this.categoryCreateLoading = true
      this.categoryCreateMessage = ''

      try {
        await deleteCategoryApi(category.id)
        if (this.currentUser?.id !== userId) return

        this.categories = this.categories.filter(item => item.id !== category.id)
        if (String(this.selectedCategoryId) === String(category.id)) this.changeCategory(null)
        await this.loadCategories()
        if (this.currentUser?.id !== userId) return

        this.categoryCreateMessage = this.categoryError
          ? '分类已删除，但分类列表刷新失败，请刷新页面'
          : '分类已删除'
      } catch (error) {
        if (this.currentUser?.id === userId) {
          this.categoryCreateMessage = error.message || '删除分类失败'
        }
      } finally {
        this.categoryCreateLoading = false
      }
    },
    // 请求全部分类，供搜索、新增及编辑表单使用
    async loadCategories() {
      this.categoryError = ''

      try {
        this.categories = await getCategories()
      } catch (error) {
        this.categoryError = error.message || '分类加载失败'
        console.error(error)
      }
    },
    // 修改筛选分类，回到第一页并重新加载商品
    changeCategory(categoryId) {
      this.selectedCategoryId = categoryId
      this.pageNum = 1
      this.loadProducts()
    },
  }
}
</script>



<template>
  <div class="app-shell">
    <header class="store-header">
      <div class="store-masthead">
        <a class="brand" href="#" @click.prevent="navigate('products')"><span class="brand-mark">M<span></span></span><span>Mini Mall<small>简单一点，生活好一点</small></span></a>
        <nav class="nav-list">
        <button :class="{ active: activeView === 'products' }" @click="navigate('products')" :aria-current="activeView === 'products' ? 'page' : undefined">商品浏览</button>
        <template v-if="currentUser">
          <button :class="{ active: activeView === 'cart' }" @click="navigate('cart')" :aria-current="activeView === 'cart' ? 'page' : undefined">购物车</button>
          <button :class="{ active: activeView === 'orders' }" @click="navigate('orders')" :aria-current="activeView === 'orders' ? 'page' : undefined">我的订单</button>
          <button :class="{ active: activeView === 'addresses' }" @click="navigate('addresses')" :aria-current="activeView === 'addresses' ? 'page' : undefined">收货地址</button>
        </template>
      </nav>
        <button class="account-button" @click="toggleAccount" aria-haspopup="dialog" :aria-expanded="accountOpen" aria-controls="account-area"><span class="avatar">{{ currentUser ? currentUser.username.slice(0, 1).toUpperCase() : 'M' }}</span><span>{{ currentUser?.username || '登录 / 注册' }}<small>{{ currentUser ? (isAdmin ? '管理员' : '商城会员') : '欢迎来到 Mini Mall' }}</small></span><span>⌄</span></button>
      </div>
      <div v-if="isAdmin" class="admin-navigation"><span>管理工作台</span><nav class="nav-list" aria-label="管理员导航">
          <button :class="{ active: activeView === 'manage' }" @click="navigate('manage')">商品与分类</button>
          <button :class="{ active: activeView === 'adminOrders' }" @click="navigate('adminOrders')">订单管理</button>
          <button :class="{ active: activeView === 'refunds' }" @click="navigate('refunds')">售后审核</button>
        </nav></div>
    </header>

    <div class="workspace" ref="workspace">
      <header class="app-header">
        <div class="breadcrumb">Mini Mall <span>/</span> {{ { products: '商品浏览', cart: '购物车', orders: '我的订单', addresses: '收货地址', manage: '商品与分类', adminOrders: '订单管理', refunds: '售后审核' }[activeView] }}</div>

      </header>

      <main>
        <ModalDialog id="account-area" class="account-dialog" title="账户中心" :open="accountOpen" :busy="accountBusy" @close="closeAccount">
          <div class="account-area">
            <div class="section-heading"><div><p class="eyebrow">ACCOUNT</p><h2>账户中心</h2></div><button type="button" @click="closeAccount" :disabled="accountBusy">关闭</button></div>
            <div v-if="!currentUser" class="account-tabs"><button type="button" :class="{ selected: accountTab === 'login' }" @click="accountTab = 'login'" :disabled="accountBusy">登录账号</button><button type="button" :class="{ selected: accountTab === 'register' }" @click="accountTab = 'register'" :disabled="accountBusy">注册账号</button></div>
            <LoginPanel v-show="currentUser || accountTab === 'login'" @user-changed="handleUserChanged" @busy-change="loginBusy = $event" />
            <RegisterPanel v-if="!currentUser" v-show="accountTab === 'register'" @busy-change="registerBusy = $event" />
          </div>
        </ModalDialog>

        <div v-if="activeView !== 'products'" class="page-intro"><div><p class="eyebrow">{{ isAdmin ? 'MINI MALL / WORKSPACE' : 'MINI MALL / EVERYDAY FINDS' }}</p><h1>{{ viewTitle }}</h1><p>{{ viewDescription }}</p></div><span class="intro-tag">{{ isAdmin ? '管理与选购，一处完成' : '把喜欢的，带回家' }}</span></div>

        <div v-show="activeView === 'products'" class="view-stack">
          <section class="surface catalog-panel" aria-label="商品列表">
            <div class="section-heading"><div><h1 class="catalog-title">发现你的下一件好物</h1><p>按分类探索，或直接搜索商品名称。</p></div><span class="count-tag">共 {{ total }} 件</span></div>
            <p v-if="categoryError" role="alert">{{ categoryError }}</p>
            <ProductSearch v-model:keyword="keyword" :categories="categories" :selected-category-id="selectedCategoryId" :loading="loading" @category-change="changeCategory" @search="searchProducts" />
            <div class="catalog-feedback" aria-live="polite"><p v-if="loading">正在加载商品…</p><p v-else-if="error" role="alert">{{ error }} <button @click="loadProducts">重新加载</button></p><p v-else class="muted">{{ message }}</p><p v-if="statusMessage" role="status">{{ statusMessage }}</p></div>
            <div v-if="!loading && !error && products.length === 0" class="empty-state"><span>⌕</span><h3>暂时没有找到商品</h3><p>试试其他关键词，或切换到全部分类。</p></div>
            <ProductTable :categories="categories" :products="products" :is-admin="isAdmin" :loading="loading" :error="error" :detail-loading="detailLoading" :edit-loading="editLoading" :status-loading="statusLoading" @view-detail="showDetail" @edit-product="startEdit" @change-status="changeStatus" />
            <ProductPagination v-if="!loading && !error && total > 0" :page-num="pageNum" :page-size="pageSize" :total="total" :loading="loading" @prev="prevPage" @next="nextPage" @page-size-change="changePageSize" />
          </section>
          <ModalDialog v-if="isAdmin && editProduct" title="编辑商品" :busy="editLoading || imageUploadLoading" @close="closeEdit">
            <ProductEditPanel class="editor-panel" :categories="categories" :key="editProduct.id" :product="editProduct" :loading="editLoading" :message="editMessage" :image-upload-loading="imageUploadLoading" :image-upload-message="imageUploadMessage" @save="saveEdit" @cancel="closeEdit" @upload-image="uploadProductImage" />
          </ModalDialog>
          <ModalDialog v-if="detailProduct || detailLoading || detailError" title="商品详情" :busy="detailLoading || cartAdding" @close="closeDetail">
            <ProductDetailPanel class="product-detail-panel" :product="detailProduct" :loading="detailLoading" :error="detailError" :is-logged-in="!!currentUser" v-model:buy-num="buyNum" @close="closeDetail" :cart-loading="cartAdding" :cart-message="cartMessage" @add-cart="addToCart" />
          </ModalDialog>
        </div>

        <div v-show="activeView === 'cart'" class="view-stack"><CartPanel class="surface" v-if="currentUser" :key="currentUser.id" ref="cartPanel" @order-created="handleCartOrderCreated" /><p class="helper-note">需要新增地址？前往 <button class="text-button" @click="navigate('addresses')">收货地址</button> 管理，保存后返回购物车继续结算。</p></div>
        <AddressPanel class="surface" v-show="activeView === 'addresses'" v-if="currentUser" :key="currentUser.id" />
        <div v-show="activeView === 'orders'" class="view-stack"><div v-if="orderMessage" class="notice" role="status">{{ orderMessage }}<span v-if="createdOrderNo"> · 订单编号：{{ createdOrderNo }}</span></div><MyOrdersPanel class="surface" v-if="currentUser" :key="currentUser.id" ref="myOrdersPanel" @order-selected="handleOrderSelected" /><OrderPanel class="surface" v-if="currentUser" :key="currentUser.id" :latest-order-no="createdOrderNo" @order-cancelled="handleOrderCancelled" @payment-changed="handlePaymentChanged" @refund-changed="handleRefundChanged" ref="orderPanel" /></div>
        <div v-show="activeView === 'manage'" v-if="isAdmin" class="management-grid"><ProductCreatePanel class="surface" :categories="categories" :key="currentUser.id" ref="productCreatePanel" :loading="createLoading" :message="createMessage" :created-product="createdProductInfo" :candidates="createdProductCandidates" :upload-loading="createImageLoading" :upload-message="createImageMessage" @create="createProduct" @upload-image="uploadCreatedProductImage" @refresh-candidates="refreshCreatedProducts" @finish="finishProductCreate" /><CategoryCreatePanel class="surface" :key="currentUser.id" ref="categoryCreatePanel" :categories="categories" :loading="categoryCreateLoading" :message="categoryCreateMessage" @create="createCategory" @delete="deleteCategory" /></div>
        <AdminOrdersPanel class="surface" v-show="activeView === 'adminOrders'" v-if="isAdmin" :key="currentUser.id" ref="adminOrdersPanel" />
        <AdminRefundPanel class="surface" v-show="activeView === 'refunds'" v-if="isAdmin" :key="currentUser.id" @refund-reviewed="handleRefundReviewed" />
      </main>
      <footer class="app-footer"><span>Mini Mall · 简单生活，从这里开始</span><span>支付与退款为模拟流程，不产生真实扣款</span></footer>
    </div>
  </div>
</template>
