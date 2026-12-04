<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createUser, deleteUser, fetchRoles, fetchUsers, updateUser } from '../api/user'
import { fetchStores } from '../api/store'
import type { Role, Store, SysUser, UserPayload } from '../api/types'

const roles = ref<Role[]>([])
const stores = ref<Store[]>([])
const users = ref<SysUser[]>([])
const loading = ref(false)
const submitting = ref(false)
const total = ref(0)

const keyword = ref('')
const roleId = ref<number | undefined>(undefined)
const page = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const editingSuperAdmin = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<UserPayload>(emptyForm())

const adminRoles = computed(() => roles.value.filter((role) => role.category === 'ADMIN'))
const userRoles = computed(() => roles.value.filter((role) => role.category === 'USER'))
const selectedRole = computed(() => roles.value.find((role) => role.id === form.roleId))
const needStore = computed(() => selectedRole.value?.category === 'USER')

const roleGroups = computed(() => [
  { label: '管理员', tag: 'danger' as const, roles: adminRoles.value },
  { label: '用户', tag: 'success' as const, roles: userRoles.value },
])

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  username: [
    { required: true, message: '请输入工号', trigger: 'blur' },
    { pattern: /^\d{10}$/, message: '工号需为 10 位数字（入职年月 + 4 位序号）', trigger: 'blur' },
  ],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

function emptyForm(): UserPayload {
  return { name: '', phone: '', jobTitle: '', username: '', password: '', roleId: null, storeId: null, status: 1 }
}

async function loadStores() {
  try {
    stores.value = await fetchStores()
  } catch {
    stores.value = []
  }
}

async function loadRoles() {
  try {
    roles.value = await fetchRoles()
  } catch {
    roles.value = []
  }
}

async function loadUsers() {
  loading.value = true
  try {
    const result = await fetchUsers({
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      roleId: roleId.value,
    })
    users.value = result.records
    total.value = result.total
  } catch {
    users.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadRoles()
  void loadStores()
  void loadUsers()
})

function handleSearch() {
  page.value = 1
  void loadUsers()
}

function handleReset() {
  keyword.value = ''
  roleId.value = undefined
  page.value = 1
  void loadUsers()
}

function handlePageChange(value: number) {
  page.value = value
  void loadUsers()
}

function handleSizeChange(value: number) {
  pageSize.value = value
  page.value = 1
  void loadUsers()
}

function openCreate() {
  editingId.value = null
  editingSuperAdmin.value = false
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

function handleRoleChange() {
  if (!needStore.value) {
    form.storeId = null
  }
}

function openEdit(user: SysUser) {
  editingId.value = user.id
  editingSuperAdmin.value = user.roleCode === 'SUPER_ADMIN'
  Object.assign(form, {
    name: user.name,
    phone: user.phone ?? '',
    jobTitle: user.jobTitle ?? '',
    username: user.username,
    password: '',
    roleId: user.roleId,
    storeId: user.storeId,
    status: user.status,
  })
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

async function submitForm() {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  if (form.roleId === null) {
    return
  }

  const password = form.password?.trim() ?? ''
  if (password.length > 0 && (password.length < 6 || password.length > 32)) {
    ElMessage.warning('密码长度需为 6-32 位')
    return
  }
  if (needStore.value && form.storeId === null) {
    ElMessage.warning('请选择所属门店')
    return
  }

  submitting.value = true
  try {
    const payload: UserPayload = {
      name: form.name,
      phone: form.phone,
      jobTitle: form.jobTitle,
      username: form.username,
      roleId: form.roleId,
      storeId: needStore.value ? form.storeId : null,
      status: form.status,
    }
    if (password.length > 0) {
      payload.password = password
    }

    if (editingId.value === null) {
      await createUser(payload)
      ElMessage.success('用户已创建')
    } else {
      await updateUser(editingId.value, payload)
      ElMessage.success('用户已更新')
    }
    dialogVisible.value = false
    await loadUsers()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

async function handleDelete(user: SysUser) {
  if (user.roleCode === 'SUPER_ADMIN') {
    ElMessage.warning('超级管理员账号不可删除')
    return
  }

  try {
    await ElMessageBox.confirm(`确定删除用户「${user.name}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  try {
    await deleteUser(user.id)
    ElMessage.success('用户已删除')
    if (users.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await loadUsers()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
    </div>

    <el-card shadow="never" class="business-card">
      <div class="role-legend">
        <div v-for="group in roleGroups" :key="group.label" class="role-group">
          <span class="role-group-label">{{ group.label }}</span>
          <el-tag v-for="role in group.roles" :key="role.id" :type="group.tag" effect="plain">
            {{ role.name }}
          </el-tag>
        </div>
        <span class="role-tip">超级管理员（老板）全系统仅一个账号，不可删除或停用</span>
      </div>
    </el-card>

    <el-card shadow="never" class="business-card">
      <el-form inline @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="姓名 / 工号"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="roleId" placeholder="全部角色" clearable style="width: 170px">
            <el-option v-for="role in roles" :key="role.id" :label="role.name" :value="role.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="business-card">
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column prop="name" label="姓名" width="140" />
        <el-table-column prop="username" label="工号" width="160" />
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="职务" width="120">
          <template #default="{ row }">{{ row.jobTitle || '—' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag :type="row.roleCategory === 'ADMIN' ? 'danger' : 'success'" effect="plain">
              {{ row.roleName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="所属门店" width="140">
          <template #default="{ row }">{{ row.storeName || '总部' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            {{ row.roleCategory === 'ADMIN' ? '管理员' : '用户' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.roleCode !== 'SUPER_ADMIN'" link type="danger" @click="handleDelete(row)">
              删除
            </el-button>
            <el-tag v-else size="small" type="warning" effect="plain">唯一</el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          :current-page="page"
          :page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? '新增用户' : '编辑用户'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="真实姓名或岗位名称" />
        </el-form-item>

        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="可选" />
        </el-form-item>

        <el-form-item label="职务">
          <el-input v-model="form.jobTitle" placeholder="如 店长 / 收银员 / 理货员" />
        </el-form-item>

        <el-form-item label="工号" prop="username">
          <el-input v-model="form.username" placeholder="10 位工号，如 2026120001" />
        </el-form-item>

        <el-form-item label="角色" prop="roleId">
          <el-select
            v-model="form.roleId"
            :disabled="editingSuperAdmin"
            placeholder="请选择角色"
            style="width: 100%"
            @change="handleRoleChange"
          >
            <el-option-group label="管理员">
              <el-option v-for="role in adminRoles" :key="role.id" :label="role.name" :value="role.id" />
            </el-option-group>
            <el-option-group label="用户">
              <el-option v-for="role in userRoles" :key="role.id" :label="role.name" :value="role.id" />
            </el-option-group>
          </el-select>
          <div v-if="editingSuperAdmin" class="form-tip">超级管理员角色不可变更</div>
        </el-form-item>

        <el-form-item v-if="needStore" label="所属门店">
          <el-select v-model="form.storeId" placeholder="请选择门店" style="width: 100%">
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="editingId !== null" label="登录密码">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="留空则不修改"
          />
        </el-form-item>
        <el-form-item v-else label="初始密码">
          <el-input model-value="123456" disabled />
          <div class="form-tip">新增用户使用默认密码 123456，首次登录需修改</div>
        </el-form-item>

        <el-form-item label="状态">
          <el-switch
            v-model="form.status"
            :active-value="1"
            :inactive-value="0"
            :disabled="editingSuperAdmin"
            active-text="启用"
            inactive-text="禁用"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.role-legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px 28px;
}

.role-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.role-group-label {
  font-size: 13px;
  color: #6b7280;
}

.role-tip {
  font-size: 12px;
  color: #9ca3af;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.4;
  color: #d97706;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
