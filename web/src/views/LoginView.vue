<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { changePasswordByLogin } from '../api/auth'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '2026120001', password: '' })

const passwordDialogVisible = ref(false)
const passwordFormRef = ref<FormInstance>()
const changing = ref(false)
const passwordForm = reactive({
  username: '',
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入工号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const passwordRules: FormRules = {
  username: [{ required: true, message: '请输入工号', trigger: 'blur' }],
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
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

function openPasswordDialog() {
  passwordForm.username = form.username.trim()
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordDialogVisible.value = true
}

async function submitPasswordChange() {
  if (!passwordFormRef.value) {
    return
  }
  try {
    await passwordFormRef.value.validate()
  } catch {
    return
  }

  changing.value = true
  try {
    await changePasswordByLogin({
      username: passwordForm.username.trim(),
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    ElMessage.success('密码修改成功，请使用新密码登录')
    passwordDialogVisible.value = false
    form.username = passwordForm.username.trim()
    form.password = ''
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    changing.value = false
  }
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
    if (auth.mustChangePassword) {
      ElMessage.warning('当前为初始密码，请先修改密码')
      await router.replace('/change-password')
      return
    }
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

      <div class="helper-row">
        <el-button link type="primary" @click="openPasswordDialog">修改密码</el-button>
      </div>
    </div>

    <el-dialog v-model="passwordDialogVisible" title="修改登录密码" width="420px" destroy-on-close>
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="80px">
        <el-form-item label="工号" prop="username">
          <el-input v-model="passwordForm.username" placeholder="请输入工号" />
        </el-form-item>
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="6-10 位字母与数字" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
            @keyup.enter="submitPasswordChange"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="changing" @click="submitPasswordChange">确认修改</el-button>
      </template>
    </el-dialog>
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

.helper-row {
  display: flex;
  justify-content: flex-end;
  margin-top: -4px;
}
</style>
