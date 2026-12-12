<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="logo">KnowledgeFlow AI</div>

      <h2>欢迎回来</h2>
      <p class="subtitle">登录你的智能知识库</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            size="large"
            autocomplete="username"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            size="large"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="submit-button"
          :loading="loading"
          @click="handleLogin"
        >
          登 录
        </el-button>
      </el-form>

      <div class="footer">
        还没有账号？
        <router-link to="/register">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api/auth'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    {
      required: true,
      message: '请输入用户名',
      trigger: 'blur'
    },
    {
      pattern: /^[a-zA-Z0-9_]{4,20}$/,
      message: '用户名必须为4-20位字母、数字或下划线',
      trigger: 'blur'
    }
  ],
  password: [
    {
      required: true,
      message: '请输入密码',
      trigger: 'blur'
    },
    {
      min: 8,
      max: 64,
      message: '密码长度必须为8-64位',
      trigger: 'blur'
    }
  ]
}

// 登录
async function handleLogin() {
  if (loading.value) return

  try {
    // 表单校验
    await formRef.value.validate()

    loading.value = true

    // 调用后端登录接口
    await login({
      username: form.username,
      password: form.password
    })

    ElMessage.success('登录成功')

    // 获取登录前想访问的页面
    const redirect = router.currentRoute.value.query.redirect

    // 如果存在合法的站内跳转地址，则返回原页面
    if (
      typeof redirect === 'string' &&
      redirect.startsWith('/') &&
      !redirect.startsWith('//')
    ) {
      await router.replace(redirect)
    } else {
      // 默认进入 AI 知识问答页面
      await router.replace('/chat')
    }

  } catch (error) {
    if (error instanceof Error) {
      ElMessage.error(error.message || '登录失败')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f5f7fb;
  padding: 20px;
  box-sizing: border-box;
}

.auth-card {
  width: 100%;
  max-width: 400px;
  padding: 40px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.06);
  box-sizing: border-box;
}

.logo {
  text-align: center;
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
  margin-bottom: 30px;
}

h2 {
  text-align: center;
  margin: 0 0 10px;
  color: #303133;
}

.subtitle {
  text-align: center;
  color: #909399;
  font-size: 14px;
  margin-bottom: 30px;
}

.submit-button {
  width: 100%;
  margin-top: 10px;
}

.footer {
  margin-top: 25px;
  text-align: center;
  font-size: 14px;
  color: #909399;
}

.footer a {
  color: #409eff;
  text-decoration: none;
  margin-left: 5px;
}

@media (max-width: 480px) {
  .auth-card {
    padding: 30px 22px;
  }
}
</style>