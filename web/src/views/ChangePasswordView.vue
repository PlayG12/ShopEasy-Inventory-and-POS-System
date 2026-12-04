<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock } from '@element-plus/icons-vue'
import { changePassword } from '../api/auth'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const rules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d)[A-Za-z0-9]{6,10}$/,
      message: '新密码需为 6-10 位字母与数字组合',
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (value !== form.newPassword) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

async function submit() {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    await changePassword({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword,
    })
    auth.mustChangePassword = false
    ElMessage.success('密码修改成功')
    await router.replace('/dashboard')
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

async function logout() {
  auth.logout()
  await router.replace('/login')
}
</script>

<template>
  <div class="password-page">
    <div class="password-card">
      <div class="brand">
        <div class="brand-logo">SE</div>
        <div>
          <div class="brand-name">ShopEasy</div>
          <div class="brand-sub">进销存 · 收银</div>
        </div>
      </div>

      <h1 class="title">修改初始密码</h1>
      <p class="subtitle">当前账号仍在使用初始密码，请修改后继续使用系统。</p>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="submit">
        <el-form-item prop="oldPassword">
          <el-input
            v-model="form.oldPassword"
            type="password"
            placeholder="原密码（初始密码为 123456）"
            :prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item prop="newPassword">
          <el-input
            v-model="form.newPassword"
            type="password"
            placeholder="新密码（6-10 位字母与数字）"
            :prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="确认新密码"
            :prefix-icon="Lock"
            show-password
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="submit-button" :loading="loading" @click="submit">
            确认修改
          </el-button>
        </el-form-item>
      </el-form>

      <el-button link type="info" @click="logout">退出登录</el-button>
    </div>
  </div>
</template>

<style scoped>
.password-page {
  display: grid;
  place-items: center;
  height: 100%;
  background: linear-gradient(135deg, #14532d 0%, #1f2937 55%, #0f172a 100%);
}

.password-card {
  width: 420px;
  padding: 32px 36px 24px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.35);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-logo {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: var(--app-sidebar-active);
  color: #fff;
  font-weight: 700;
}

.brand-name {
  font-size: 16px;
  font-weight: 600;
}

.brand-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #9ca3af;
}

.title {
  margin: 24px 0 0;
  font-size: 22px;
  font-weight: 700;
}

.subtitle {
  margin: 6px 0 22px;
  font-size: 13px;
  color: #6b7280;
  line-height: 1.6;
}

.submit-button {
  width: 100%;
}
</style>
