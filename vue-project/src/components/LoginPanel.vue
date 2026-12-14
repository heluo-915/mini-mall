<script>
export default {
    emits: ['user-changed', 'busy-change'],
    // 初始化当前组件的数据、表单或界面状态
    data() {
        return {
            loginForm: {
                username: '',
                password: ''
            },
            loginLoading: false,
            loginMessage: '',
            currentUser: null
        }
    },
    // 组件首次挂载时检查登录会话，并向父组件同步用户
    mounted() {
        this.checkSession()
    },
    watch: {
        // 登录请求状态变化时通知父组件，控制账户弹窗交互
        loginLoading(value) { this.$emit('busy-change', value) }
    },
    methods: {
        // 提交账号密码，成功后同步登录用户并清空密码
        async login() {
            if (this.loginLoading) {
                return
            }

            this.loginLoading = true
            this.loginMessage = ''

            try {
                const response = await fetch('/api/auth/login', {
                    method: 'POST',
                    credentials: 'same-origin',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(this.loginForm)
                })

                const data = await response.json()

                if (!response.ok) {
                    this.loginMessage = data.message || '登录失败'
                    return
                }

                this.currentUser = data
                this.$emit('user-changed', data)

                this.loginMessage = '登录成功'
                this.loginForm.password = ''
            } catch (error) {
                this.loginMessage = '请求失败，请检查网络或后端服务'
                console.error(error)
            } finally {
                this.loginLoading = false
            }
        },
        // 请求当前会话用户，恢复登录展示或提示未登录
        async checkSession() {
            this.loginLoading = true

            try {
                const response = await fetch('/api/auth/me')

                if (response.status === 401) {
                    this.currentUser = null
                    this.$emit('user-changed', null)
                    this.loginMessage = '请先登录'
                    return
                }

                if (!response.ok) {
                    throw new Error('HTTP状态码：' + response.status)
                }

                const user = await response.json()

                this.currentUser = user
                this.$emit('user-changed', user)
                this.loginMessage = '登录状态已恢复'
            } catch (error) {
                this.loginMessage = '无法检查登录状态，请稍后重试'
                console.error(error)
            } finally {
                this.loginLoading = false
            }
        },
        // 请求注销会话，清空当前用户并通知父组件
        async logout() {
            if (this.loginLoading) {
                return
            }

            this.loginLoading = true
            this.loginMessage = ''

            try {
                const response = await fetch('/api/auth/logout', {
                    method: 'POST'
                })

                if (!response.ok) {
                    this.loginMessage = '退出失败，请重试'
                    return
                }

                this.currentUser = null
                this.$emit('user-changed', null)
                this.loginForm.password = ''
                this.loginMessage = '已退出登录'
            } catch (error) {
                this.loginMessage = '请求失败，请检查网络或后端服务'
                console.error(error)
            } finally {
                this.loginLoading = false
            }
        }
    }
}
</script>

<template>
  <section>
    <div v-if="currentUser" class="signed-in">
      <span class="avatar">{{ currentUser.username.slice(0, 1).toUpperCase() }}</span>
      <div><h3>{{ currentUser.username }}</h3><p>{{ currentUser.role === 'ADMIN' ? '管理员账号' : '商城会员' }} · 已登录</p></div>
      <button type="button" @click="logout" :disabled="loginLoading">退出登录</button>
      <button type="button" @click="checkSession" :disabled="loginLoading">检查登录状态</button>
    </div>
    <form v-else @submit.prevent="login">
      <label>用户名<input v-model="loginForm.username" autocomplete="username" placeholder="请输入用户名" :disabled="loginLoading" required /></label>
      <label>密码<input type="password" v-model="loginForm.password" autocomplete="current-password" placeholder="请输入密码" :disabled="loginLoading" required /></label>
      <div class="auth-actions"><button type="submit" :disabled="loginLoading">{{ loginLoading ? '登录中…' : '登录账号' }}</button><button type="button" @click="checkSession" :disabled="loginLoading">检查登录状态</button></div>
    </form>
    <p v-if="loginMessage" class="helper-note" style="margin-top: 12px" role="status">{{ loginMessage }}</p>
  </section>
</template>
