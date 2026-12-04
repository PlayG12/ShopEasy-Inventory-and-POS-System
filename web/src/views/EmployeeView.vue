<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Refresh, Search, Plus } from '@element-plus/icons-vue'
import { createEmployee, fetchEmployees, updateEmployee } from '../api/employee'
import { fetchStores } from '../api/store'
import { fetchRoles } from '../api/user'
import type {
  EmployeeCreatePayload,
  EmployeePayload,
  Role,
  Store,
  SysUser,
} from '../api/types'

const stores = ref<Store[]>([])
const roles = ref<Role[]>([])
const employees = ref<SysUser[]>([])
const loading = ref(false)
const submitting = ref(false)
const total = ref(0)

const keyword = ref('')
const storeId = ref<number | undefined>(undefined)
const page = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const editingUser = ref<SysUser | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<EmployeePayload>(emptyForm())

const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive<EmployeeCreatePayload>(emptyCreateForm())

const statusOptions = [
  { value: 1, label: '在职', type: 'success' as const },
  { value: 2, label: '请假', type: 'warning' as const },
  { value: 3, label: '出差', type: 'primary' as const },
  { value: 0, label: '离职', type: 'info' as const },
]

const assignableRoles = computed(() => roles.value.filter((item) => item.code !== 'SUPER_ADMIN'))
const createRole = computed(() => roles.value.find((item) => item.id === createForm.roleId))
const createNeedsStore = computed(() => createRole.value?.category === 'USER')

const isUserRole = computed(() => editingUser.value?.roleCategory === 'USER')
const isSuperAdmin = computed(() => editingUser.value?.roleCode === 'SUPER_ADMIN')

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
}

const createRules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

function emptyForm(): EmployeePayload {
  return { name: '', phone: '', jobTitle: '', storeId: null, status: 1 }
}

function emptyCreateForm(): EmployeeCreatePayload {
  return { name: '', phone: '', jobTitle: '', roleId: undefined as unknown as number, storeId: null, status: 1 }
}

function statusLabel(value: number) {
  return statusOptions.find((item) => item.value === value)?.label ?? '在职'
}

function statusType(value: number) {
  return statusOptions.find((item) => item.value === value)?.type ?? 'success'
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

async function loadEmployees() {
  loading.value = true
  try {
    const result = await fetchEmployees({
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      storeId: storeId.value,
    })
    employees.value = result.records
    total.value = result.total
  } catch {
    employees.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadStores()
  void loadRoles()
  void loadEmployees()
})

function handleSearch() {
  page.value = 1
  void loadEmployees()
}

function handleReset() {
  keyword.value = ''
  storeId.value = undefined
  page.value = 1
  void loadEmployees()
}

function handlePageChange(value: number) {
  page.value = value
  void loadEmployees()
}

function handleSizeChange(value: number) {
  pageSize.value = value
  page.value = 1
  void loadEmployees()
}

function openEdit(user: SysUser) {
  editingUser.value = user
  Object.assign(form, {
    name: user.name,
    phone: user.phone ?? '',
    jobTitle: user.jobTitle ?? '',
    storeId: user.storeId,
    status: user.status,
  })
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

async function submitForm() {
  if (!formRef.value || !editingUser.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  if (isUserRole.value && form.storeId === null) {
    ElMessage.warning('请选择所属门店')
    return
  }

  submitting.value = true
  try {
    await updateEmployee(editingUser.value.id, {
      name: form.name,
      phone: form.phone,
      jobTitle: form.jobTitle,
      storeId: isUserRole.value ? form.storeId : null,
      status: form.status,
    })
    ElMessage.success('员工信息已更新')
    dialogVisible.value = false
    await loadEmployees()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

function openCreate() {
  Object.assign(createForm, emptyCreateForm())
  createVisible.value = true
  void nextTick(() => createFormRef.value?.clearValidate())
}

function handleCreateRoleChange() {
  if (!createNeedsStore.value) {
    createForm.storeId = null
  }
}

async function submitCreate() {
  if (!createFormRef.value) {
    return
  }
  try {
    await createFormRef.value.validate()
  } catch {
    return
  }
  if (!createForm.roleId) {
    ElMessage.warning('请选择角色')
    return
  }
  if (createNeedsStore.value && !createForm.storeId) {
    ElMessage.warning('请选择所属门店')
    return
  }

  creating.value = true
  try {
    const created = await createEmployee({
      name: createForm.name,
      phone: createForm.phone,
      jobTitle: createForm.jobTitle,
      roleId: createForm.roleId,
      storeId: createNeedsStore.value ? createForm.storeId : null,
      status: createForm.status,
    })
    ElMessage.success(`新增成功，工号 ${created.username}，初始密码 123456`)
    createVisible.value = false
    await loadEmployees()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    creating.value = false
  }
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增员工</el-button>
    </div>

    <el-card shadow="never" class="business-card">
      <el-form inline @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="姓名 / 工号 / 手机号"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="门店">
          <el-select v-model="storeId" placeholder="全部门店" clearable style="width: 180px">
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="business-card">
      <el-table v-loading="loading" :data="employees" stripe>
        <el-table-column prop="name" label="姓名" width="140" />
        <el-table-column prop="username" label="工号" width="150" />
        <el-table-column prop="phone" label="手机号" width="150">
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
        <el-table-column label="所属门店" width="150">
          <template #default="{ row }">{{ row.storeName || '总部' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" title="编辑员工" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="工号">
          <el-input :model-value="editingUser?.username" disabled />
        </el-form-item>
        <el-form-item label="角色">
          <el-input :model-value="editingUser?.roleName" disabled />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="员工姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="可选" />
        </el-form-item>
        <el-form-item label="职务">
          <el-input v-model="form.jobTitle" placeholder="如 店长 / 收银员 / 理货员" />
        </el-form-item>
        <el-form-item label="所属门店">
          <el-select
            v-model="form.storeId"
            placeholder="请选择门店"
            style="width: 100%"
            :disabled="!isUserRole"
          >
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <div v-if="!isUserRole" class="form-tip">管理员不归属具体门店</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%" :disabled="isSuperAdmin">
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <div v-if="isSuperAdmin" class="form-tip">超级管理员不可设为离职</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="createVisible" title="新增员工" width="560px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="90px">
        <el-form-item label="工号">
          <el-input model-value="提交后自动生成" disabled />
          <div class="form-tip">格式为「入职年月 + 4 位序号」，与现有工号一致</div>
        </el-form-item>
        <el-form-item label="角色" prop="roleId">
          <el-select
            v-model="createForm.roleId"
            placeholder="请选择角色"
            style="width: 100%"
            @change="handleCreateRoleChange"
          >
            <el-option v-for="item in assignableRoles" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="createForm.name" placeholder="员工姓名" maxlength="50" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createForm.phone" placeholder="可选" maxlength="11" />
        </el-form-item>
        <el-form-item label="职务">
          <el-input v-model="createForm.jobTitle" placeholder="如 店长 / 收银员 / 理货员" />
        </el-form-item>
        <el-form-item v-if="createNeedsStore" label="所属门店" required>
          <el-select v-model="createForm.storeId" placeholder="请选择门店" style="width: 100%">
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-else-if="createForm.roleId" label="所属门店">
          <el-input model-value="管理员不归属具体门店" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="createForm.status" style="width: 100%">
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <div class="form-tip" style="margin-left: 90px">
          初始密码为 123456，员工首次登录后需修改密码。
        </div>
      </el-form>

      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">确认新增</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
