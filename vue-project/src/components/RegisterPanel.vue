<script>
export default {
    emits: ['busy-change'],
    // 初始化当前组件的数据、表单或界面状态
    data() {
        return {
            registerForm: {
                username: '',
                password: ''
            },
            registerLoading: false,
            registerMessage: ''
        }
    },
    watch: {
        // 注册请求状态变化时通知父组件，控制账户弹窗交互
        registerLoading(value) { this.$emit('busy-change', value) }
    },
    methods: {
        // 提交注册表单，成功后提示登录并清空密码
        async register() {
            if (this.registerLoading) {
                return
            }

            this.registerLoading = true
            this.registerMessage = ''

            try {
                const response = await fetch('/api/auth/register', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(this.registerForm)
                })

                if (!response.ok) {
                    const data = await response.json()
                    this.registerMessage = data.message || '注册失败'
                    return
                }

                this.registerMessage = '注册成功，请使用新账号登录'
                this.registerForm.password = ''
            } catch (error) {
                this.registerMessage = '请求失败，请检查网络或后端服务'
                console.error(error)
            } finally {
                this.registerLoading = false
            }
        }
    }
}
</script>

<template>
    <section>
        <h2>用户注册</h2>
        <form @submit.prevent="register">
            <div>
                <label>
                    用户名：
                    <input v-model="registerForm.username" autocomplete="username" :disabled="registerLoading" />
                </label>
            </div>

            <div>
                <label>
                    密码：
                    <input v-model="registerForm.password" type="password" autocomplete="new-password"
                        :disabled="registerLoading" />
                </label>
            </div>
            <button type="submit" :disabled="registerLoading">
                {{ registerLoading ? '注册中...' : '注册' }}
            </button>
        </form>
        <p v-if="registerMessage">{{ registerMessage }}</p>
    </section>
</template>