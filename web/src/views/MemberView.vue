<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createMember, deleteMember, fetchMembers, updateMember } from '../api/member'
import { fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { Member, Store } from '../api/types'

const auth = useAuthStore()

const members = ref<Member[]>([])
const stores = ref<Store[]>([])
const total = ref(0)
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const storeId = ref<number | undefined>(undefined)

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const editingMember = ref<Member | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({
  name: '',
  phone: '',
  balance: undefined as number | undefined,
  discount: undefined as number | undefined,
  storeId: null as number | null,
  memberType: 'STORE' as 'STORE' | 'PREMIUM',
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入会员姓名', trigger: 'blur' },
    { pattern: /^[\u4e00-\u9fa5]{1,2}XX$/, message: '会员姓名格式为「姓XX」，如 陈XX', trigger: 'blur' },
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入 11 位手机号', trigger: 'blur' },
  ],
  storeId: [{ required: auth.isAdmin, message: '请选择所属门店', trigger: 'change' }],
}

function emptyForm() {
  return {
    name: '',
    phone: '',
    balance: undefined as number | undefined,
    discount: undefined as number | undefined,
    storeId: auth.isAdmin ? null : (auth.user?.storeId ?? null),
    memberType: 'STORE' as 'STORE' | 'PREMIUM',
  }
}

async function loadStores() {
  if (!auth.isAdmin) {
    return
  }
  try {
    stores.value = await fetchStores()
  } catch {
    stores.value = []
  }
}

async function loadMembers() {
  loading.value = true
  try {
    const result = await fetchMembers({
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      storeId: auth.isAdmin ? storeId.value : undefined,
    })
    members.value = result.records
    total.value = result.total
  } catch {
    members.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadStores()
  void loadMembers()
})

function handleSearch() {
  page.value = 1
  void loadMembers()
}

function handleReset() {
  keyword.value = ''
  storeId.value = undefined
  page.value = 1
  void loadMembers()
}

function handlePageChange(value: number) {
  page.value = value
  void loadMembers()
}

function openCreate() {
  editingId.value = null
  editingMember.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

function openEdit(member: Member) {
  editingId.value = member.id
  editingMember.value = member
  form.name = member.name
  form.phone = member.phone
  form.balance = Number(member.balance)
  form.discount = member.discount === null ? undefined : Number(member.discount)
  form.storeId = member.storeId
  form.memberType = member.memberType === 'PREMIUM' ? 'PREMIUM' : 'STORE'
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
  if (form.discount !== undefined && (form.discount < 0 || form.discount > 1)) {
    ElMessage.warning('会员优惠需在 0-1 之间')
    return
  }

  submitting.value = true
  try {
    if (editingId.value === null) {
      await createMember({
        name: form.name.trim(),
        phone: form.phone.trim(),
        balance: form.balance ?? null,
        discount: form.discount ?? null,
        storeId: auth.isAdmin ? form.storeId : null,
        memberType: form.memberType,
      })
      ElMessage.success('会员已新增')
    } else {
      await updateMember(editingId.value, {
        phone: form.phone.trim(),
        balance: form.balance ?? null,
        discount: form.discount ?? null,
      })
      ElMessage.success('会员已修改')
    }
    dialogVisible.value = false
    await loadMembers()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

function canManage(member: Member) {
  return auth.isAdmin || member.storeId === auth.user?.storeId
}

async function handleDelete(member: Member) {
  try {
    await ElMessageBox.confirm(`确定删除会员「${member.name}」吗？`, '删除会员', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  try {
    await deleteMember(member.id)
    ElMessage.success('会员已删除')
    if (members.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await loadMembers()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增会员</el-button>
    </div>

    <el-card shadow="never" class="business-card">
      <el-form inline @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="姓名 / 手机号"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item v-if="auth.isAdmin" label="门店">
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
      <el-table v-loading="loading" :data="members" stripe>
        <el-table-column v-if="auth.isAdmin" prop="storeName" label="登记门店" width="130" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column label="会员类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.memberType === 'PREMIUM' ? 'warning' : 'info'" effect="plain">
              {{ row.memberType === 'PREMIUM' ? '高级会员' : '门店会员' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column label="会员余额" width="120" align="right">
          <template #default="{ row }">¥{{ Number(row.balance).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="会员优惠" width="110" align="center">
          <template #default="{ row }">
            {{ row.discount === null ? '—' : Number(row.discount).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column label="会员登记人" min-width="170">
          <template #default="{ row }">{{ row.registeredByName }}（{{ row.registeredByNo }}）</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="登记时间" width="170" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <template v-if="canManage(row)">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            </template>
            <span v-else class="readonly-hint">仅可查看</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :current-page="page"
          :page-size="pageSize"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? '新增会员' : '编辑会员'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item v-if="editingMember" label="所属门店">
          <el-input :model-value="editingMember.storeName" disabled />
        </el-form-item>
        <el-form-item v-else-if="auth.isAdmin" label="所属门店" prop="storeId">
          <el-select v-model="form.storeId" placeholder="请选择门店" style="width: 100%">
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="所属门店">
          <el-input :model-value="auth.user?.storeName || '—'" disabled />
        </el-form-item>

        <el-form-item label="会员类型">
          <el-radio-group v-if="editingId === null" v-model="form.memberType">
            <el-radio value="STORE">门店会员</el-radio>
            <el-radio value="PREMIUM">高级会员</el-radio>
          </el-radio-group>
          <el-tag v-else :type="form.memberType === 'PREMIUM' ? 'warning' : 'info'" effect="plain">
            {{ form.memberType === 'PREMIUM' ? '高级会员（全部门店通用）' : '门店会员（仅本店）' }}
          </el-tag>
        </el-form-item>
        <div class="discount-hint">门店会员仅限登记门店使用；高级会员可在公司旗下所有门店使用。</div>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" maxlength="50" placeholder="如 陈XX" :disabled="editingId !== null" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="会员余额">
              <el-input-number
                v-model="form.balance"
                :min="0"
                :precision="2"
                :step="10"
                style="width: 100%"
                placeholder="可选"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="会员优惠">
              <el-input-number
                v-model="form.discount"
                :min="0"
                :max="1"
                :precision="2"
                :step="0.05"
                style="width: 100%"
                placeholder="可选"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="discount-hint">会员优惠范围 0-1，1 表示原价，0 表示免费。</div>

        <el-form-item label="会员登记人">
          <el-input
            :model-value="editingMember
              ? `${editingMember.registeredByName}（${editingMember.registeredByNo}）`
              : `${auth.user?.name || ''}（${auth.user?.username || ''}）`"
            disabled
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
.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.discount-hint {
  margin: -8px 0 14px 100px;
  font-size: 12px;
  color: #9ca3af;
}

.readonly-hint {
  font-size: 12px;
  color: #9ca3af;
}
</style>
