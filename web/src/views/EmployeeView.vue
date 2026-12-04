<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { fetchEmployees, updateEmployee } from '../api/employee'
import { fetchStores } from '../api/store'
import type { EmployeePayload, Store, SysUser } from '../api/types'

const stores = ref<Store[]>([])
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

const isUserRole = computed(() => editingUser.value?.roleCategory === 'USER')
const isSuperAdmin = computed(() => editingUser.value?.roleCode === 'SUPER_ADMIN')

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
}

function emptyForm(): EmployeePayload {
  return { name: '', phone: '', jobTitle: '', storeId: null, status: 1 }
}

async function loadStores() {
  try {
    stores.value = await fetchStores()
  } catch {
    stores.value = []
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

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}
</script>

<template>
  <div class="page">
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
          <el-switch
            v-model="form.status"
            :active-value="1"
            :inactive-value="0"
            :disabled="isSuperAdmin"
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
