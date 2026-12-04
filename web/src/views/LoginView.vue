<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '2026120001', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入工号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const demoAccounts = [
  { username: '2026120001', label: '超级管理员' },
  { username: '2026120010', label: '技术主管' },
  { username: '2026120003', label: '江汉食品店经理' },
  { username: '2026120006', label: '武昌五金店经理' },
  { username: '2026120004', label: '江汉食品店店员' },
]

function fillAccount(username: string) {
  form.username = username
  form.password = '123456'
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
    await auth.login(form.username.trim(), form.password)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect
    await router.replace(typeof redirect === 'string' ? redirect : '/dashboard')
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <div class="brand-logo">SE</div>
        <div>
          <div class="brand-name">ShopEasy</div>
          <div class="brand-sub">进销存 · 收银</div>
        </div>
      </div>

      <h1 class="login-title">登录系统</h1>
      <p class="login-subtitle">请使用您的工号登录</p>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="工号" :prefix-icon="User" autocomplete="username" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            :prefix-icon="Lock"
            show-password
            autocomplete="current-password"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="submit">登录</el-button>
        </el-form-item>
      </el-form>

      <div class="demo-box">
        <div class="demo-title">演示工号（密码均为 123456）</div>
        <div class="demo-list">
          <el-button
            v-for="item in demoAccounts"
            :key="item.username"
            link
            type="primary"
            @click="fillAccount(item.username)"
          >
            {{ item.label }} {{ item.username }}
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  place-items: center;
  height: 100%;
  background: linear-gradient(135deg, #14532d 0%, #1f2937 55%, #0f172a 100%);
}

.login-card {
  width: 400px;
  padding: 32px 36px 28px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.35);
}

.login-brand {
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
  letter-spacing: 0.5px;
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

.login-title {
  margin: 24px 0 0;
  font-size: 22px;
  font-weight: 700;
}

.login-subtitle {
  margin: 6px 0 22px;
  font-size: 13px;
  color: #6b7280;
}

.login-button {
  width: 100%;
}

.demo-box {
  margin-top: 8px;
  padding-top: 16px;
  border-top: 1px dashed #e5e7eb;
}

.demo-title {
  font-size: 12px;
  color: #9ca3af;
}

.demo-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  margin-top: 8px;
}

.demo-list :deep(.el-button) {
  font-size: 12px;
}
</style>
