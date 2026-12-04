<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { deleteStoreLog, fetchStoreBills, fetchStoreEmployees, fetchStoreLogs, fetchStoreProducts, fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { OperationLog, Product, Store, StoreBill, SysUser } from '../api/types'

const auth = useAuthStore()

const stores = ref<Store[]>([])
const activeStoreId = ref<number | null>(null)
const activeTab = ref('employees')

const employees = ref<SysUser[]>([])
const employeeTotal = ref(0)
const employeeKeyword = ref('')
const employeePage = ref(1)
const employeeLoading = ref(false)

const products = ref<Product[]>([])
const productTotal = ref(0)
const productKeyword = ref('')
const productPage = ref(1)
const productLoading = ref(false)

const logs = ref<OperationLog[]>([])
const logTotal = ref(0)
const logPage = ref(1)
const logLoading = ref(false)
const canDeleteAnyLog = computed(() => auth.user?.roleCode === 'SUPER_ADMIN')

const bills = ref<StoreBill[]>([])
const billTotal = ref(0)
const billKeyword = ref('')
const billPage = ref(1)
const billLoading = ref(false)
const billDetailVisible = ref(false)
const activeBill = ref<StoreBill | null>(null)

const pageSize = 10

const activeStore = computed(() => stores.value.find((item) => item.id === activeStoreId.value) ?? null)

async function loadStores() {
  try {
    stores.value = await fetchStores()
    if (stores.value.length > 0) {
      activeStoreId.value = stores.value[0].id
    }
  } catch {
    stores.value = []
  }
}

async function loadEmployees() {
  if (activeStoreId.value === null) {
    employees.value = []
    employeeTotal.value = 0
    return
  }
  employeeLoading.value = true
  try {
    const result = await fetchStoreEmployees(activeStoreId.value, {
      page: employeePage.value,
      size: pageSize,
      keyword: employeeKeyword.value.trim() || undefined,
    })
    employees.value = result.records
    employeeTotal.value = result.total
  } catch {
    employees.value = []
    employeeTotal.value = 0
  } finally {
    employeeLoading.value = false
  }
}

async function loadProducts() {
  if (activeStoreId.value === null) {
    products.value = []
    productTotal.value = 0
    return
  }
  productLoading.value = true
  try {
    const result = await fetchStoreProducts(activeStoreId.value, {
      page: productPage.value,
      size: pageSize,
      keyword: productKeyword.value.trim() || undefined,
    })
    products.value = result.records
    productTotal.value = result.total
  } catch {
    products.value = []
    productTotal.value = 0
  } finally {
    productLoading.value = false
  }
}

async function loadBills() {
  if (activeStoreId.value === null) {
    bills.value = []
    billTotal.value = 0
    return
  }
  billLoading.value = true
  try {
    const result = await fetchStoreBills(activeStoreId.value, {
      page: billPage.value,
      size: pageSize,
      keyword: billKeyword.value.trim() || undefined,
    })
    bills.value = result.records
    billTotal.value = result.total
  } catch {
    bills.value = []
    billTotal.value = 0
  } finally {
    billLoading.value = false
  }
}

async function loadLogs() {
  if (activeStoreId.value === null) {
    logs.value = []
    logTotal.value = 0
    return
  }
  logLoading.value = true
  try {
    const result = await fetchStoreLogs(activeStoreId.value, {
      page: logPage.value,
      size: pageSize,
    })
    logs.value = result.records
    logTotal.value = result.total
  } catch {
    logs.value = []
    logTotal.value = 0
  } finally {
    logLoading.value = false
  }
}

function handleStoreChange() {
  employeePage.value = 1
  productPage.value = 1
  billPage.value = 1
  logPage.value = 1
  employeeKeyword.value = ''
  productKeyword.value = ''
  billKeyword.value = ''
  void loadEmployees()
  void loadProducts()
  void loadBills()
  void loadLogs()
}

function searchEmployees() {
  employeePage.value = 1
  void loadEmployees()
}

function searchProducts() {
  productPage.value = 1
  void loadProducts()
}

function searchBills() {
  billPage.value = 1
  void loadBills()
}

function openBillDetail(bill: StoreBill) {
  activeBill.value = bill
  billDetailVisible.value = true
}

function handleEmployeePage(value: number) {
  employeePage.value = value
  void loadEmployees()
}

function handleProductPage(value: number) {
  productPage.value = value
  void loadProducts()
}

function handleBillPage(value: number) {
  billPage.value = value
  void loadBills()
}

function handleLogPage(value: number) {
  logPage.value = value
  void loadLogs()
}

async function handleDeleteLog(log: OperationLog) {
  if (activeStoreId.value === null) {
    return
  }
  try {
    await ElMessageBox.confirm('删除后不可恢复，确定删除这条日志吗？', '删除日志', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  try {
    await deleteStoreLog(activeStoreId.value, log.id)
    ElMessage.success('日志已删除')
    if (logs.value.length === 1 && logPage.value > 1) {
      logPage.value -= 1
    }
    await loadLogs()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

function payTypeText(payType: string) {
  if (payType === 'BALANCE') {
    return '会员余额'
  }
  if (payType === 'MIXED') {
    return '余额 + 现金'
  }
  return '现金'
}

function payTypeTag(payType: string): 'success' | 'warning' | 'info' {
  if (payType === 'BALANCE') {
    return 'success'
  }
  if (payType === 'MIXED') {
    return 'warning'
  }
  return 'info'
}

onMounted(async () => {
  await loadStores()
  if (activeStoreId.value !== null) {
    await Promise.all([loadEmployees(), loadProducts(), loadBills(), loadLogs()])
  }
})
</script>

<template>
  <div class="page">
    <el-card shadow="never" class="business-card">
      <div class="store-bar">
        <el-form inline @submit.prevent>
          <el-form-item label="门店">
            <el-select
              v-model="activeStoreId"
              style="width: 220px"
              :disabled="stores.length <= 1"
              @change="handleStoreChange"
            >
              <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-form>
        <el-tag v-if="activeStore" :type="activeStore.status === 1 ? 'success' : 'info'" effect="plain">
          {{ activeStore.status === 1 ? '营业中' : '已停业' }}
        </el-tag>
      </div>

      <el-descriptions v-if="activeStore" :column="4" border size="small" class="store-info">
        <el-descriptions-item label="门店名称">{{ activeStore.name }}</el-descriptions-item>
        <el-descriptions-item label="门店编码">{{ activeStore.code }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ activeStore.phone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="门店地址">{{ activeStore.address || '—' }}</el-descriptions-item>
      </el-descriptions>

      <el-empty v-else description="当前账号未绑定门店" />
    </el-card>

    <el-card v-if="activeStore" shadow="never" class="business-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="本店店员" name="employees">
          <div class="tab-toolbar">
            <el-input
              v-model="employeeKeyword"
              placeholder="姓名 / 工号 / 手机号"
              clearable
              :prefix-icon="Search"
              style="width: 240px"
              @keyup.enter="searchEmployees"
            />
            <el-button type="primary" :icon="Search" @click="searchEmployees">查询</el-button>
          </div>

          <el-table v-loading="employeeLoading" :data="employees" stripe>
            <el-table-column prop="name" label="姓名" width="150" />
            <el-table-column prop="username" label="工号" width="160" />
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
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                  {{ row.status === 1 ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="employeeTotal"
              :current-page="employeePage"
              :page-size="pageSize"
              @current-change="handleEmployeePage"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="本店商品" name="products">
          <div class="tab-toolbar">
            <el-input
              v-model="productKeyword"
              placeholder="编码 / 条码 / 名称"
              clearable
              :prefix-icon="Search"
              style="width: 240px"
              @keyup.enter="searchProducts"
            />
            <el-button type="primary" :icon="Search" @click="searchProducts">查询</el-button>
          </div>

          <el-table v-loading="productLoading" :data="products" stripe>
            <el-table-column prop="sku" label="商品编码" width="130" />
            <el-table-column prop="name" label="商品名称" min-width="180" show-overflow-tooltip />
            <el-table-column prop="categoryName" label="分类" width="110" />
            <el-table-column prop="unit" label="单位" width="80" />
            <el-table-column label="售价" width="110" align="right">
              <template #default="{ row }">¥{{ Number(row.salePrice).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="库存" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.stock <= row.warningStock ? 'danger' : 'success'" effect="plain">
                  {{ row.stock }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                  {{ row.status === 1 ? '在售' : '停售' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="productTotal"
              :current-page="productPage"
              :page-size="pageSize"
              @current-change="handleProductPage"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="本店账单" name="bills">
          <div class="log-hint">
            <el-tag type="info" effect="plain">只读</el-tag>
            <span>账单由收银台支付成功时自动生成，任何角色均不可修改或删除。</span>
          </div>

          <div class="tab-toolbar">
            <el-input
              v-model="billKeyword"
              placeholder="账单号 / 客户姓名 / 手机号"
              clearable
              :prefix-icon="Search"
              style="width: 280px"
              @keyup.enter="searchBills"
            />
            <el-button type="primary" :icon="Search" @click="searchBills">查询</el-button>
          </div>

          <el-table v-loading="billLoading" :data="bills" stripe row-key="id">
            <el-table-column prop="billNo" label="账单号" width="190" />
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column label="客户" min-width="150">
              <template #default="{ row }">
                {{ row.customerName }}
                <span v-if="row.customerPhone" class="bill-phone">{{ row.customerPhone }}</span>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.memberId ? 'success' : 'info'" effect="plain">
                  {{ row.memberId ? '会员' : '散客' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="支付方式" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="payTypeTag(row.payType)" effect="plain">{{ payTypeText(row.payType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="应收" width="110" align="right">
              <template #default="{ row }">¥{{ Number(row.payable).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="余额支付" width="110" align="right">
              <template #default="{ row }">¥{{ Number(row.balancePaid).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="现金支付" width="110" align="right">
              <template #default="{ row }">¥{{ Number(row.cashPaid).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="找零" width="100" align="right">
              <template #default="{ row }">¥{{ Number(row.cashChange).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="收银员" width="150">
              <template #default="{ row }">{{ row.cashierName }}（{{ row.cashierNo }}）</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link type="primary" @click="openBillDetail(row)">查看明细</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="billTotal"
              :current-page="billPage"
              :page-size="pageSize"
              @current-change="handleBillPage"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="本店日志" name="logs">
          <div class="log-hint">
            <el-tag type="info" effect="plain">只读</el-tag>
            <span>日志由系统自动记录，仅老板可删除，其他角色不可修改。</span>
          </div>

          <el-table v-loading="logLoading" :data="logs" stripe>
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column prop="employeeName" label="员工" width="110" />
            <el-table-column prop="employeeNo" label="工号" width="140" />
            <el-table-column label="模块" width="110">
              <template #default="{ row }">
                <el-tag type="info" effect="plain">{{ row.module }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="action" label="操作" width="130" />
            <el-table-column prop="detail" label="详情" min-width="240" show-overflow-tooltip>
              <template #default="{ row }">{{ row.detail || '—' }}</template>
            </el-table-column>
            <el-table-column v-if="canDeleteAnyLog" label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" @click="handleDeleteLog(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="logTotal"
              :current-page="logPage"
              :page-size="pageSize"
              @current-change="handleLogPage"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="billDetailVisible" title="账单明细" width="780px">
      <template v-if="activeBill">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="账单号">{{ activeBill.billNo }}</el-descriptions-item>
          <el-descriptions-item label="客户">
            {{ activeBill.customerName }}
            <span v-if="activeBill.customerPhone">（{{ activeBill.customerPhone }}）</span>
          </el-descriptions-item>
          <el-descriptions-item label="支付方式">{{ payTypeText(activeBill.payType) }}</el-descriptions-item>
          <el-descriptions-item label="应收金额">
            ¥{{ Number(activeBill.payable).toFixed(2) }}
          </el-descriptions-item>
          <el-descriptions-item label="收银员">
            {{ activeBill.cashierName }}（{{ activeBill.cashierNo }}）
          </el-descriptions-item>
          <el-descriptions-item label="时间">{{ activeBill.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="activeBill.items" size="small" border class="bill-detail-table">
          <el-table-column prop="productName" label="商品名称" min-width="180" />
          <el-table-column prop="sku" label="商品编码" width="140">
            <template #default="{ row }">{{ row.sku || '—' }}</template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="80">
            <template #default="{ row }">{{ row.unit || '—' }}</template>
          </el-table-column>
          <el-table-column label="单价" width="110" align="right">
            <template #default="{ row }">¥{{ Number(row.unitPrice).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="80" align="center" />
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }">¥{{ Number(row.amount).toFixed(2) }}</template>
          </el-table-column>
        </el-table>

        <div class="bill-detail-summary">
          <span>商品总额 ¥{{ Number(activeBill.subtotal).toFixed(2) }}</span>
          <span>优惠 ¥{{ Number(activeBill.discountAmount).toFixed(2) }}</span>
          <span class="emphasis">应收 ¥{{ Number(activeBill.payable).toFixed(2) }}</span>
          <span>余额支付 ¥{{ Number(activeBill.balancePaid).toFixed(2) }}</span>
          <span>现金支付 ¥{{ Number(activeBill.cashPaid).toFixed(2) }}</span>
          <span v-if="Number(activeBill.cashChange) > 0">找零 ¥{{ Number(activeBill.cashChange).toFixed(2) }}</span>
        </div>
      </template>

      <template #footer>
        <el-button @click="billDetailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.store-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.store-info {
  margin-top: 4px;
}

.tab-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 14px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.log-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
  font-size: 13px;
  color: #6b7280;
}

.bill-detail-table {
  margin-top: 16px;
}

.bill-detail-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  margin-top: 12px;
  font-size: 13px;
  color: #374151;
}

.bill-detail-summary .emphasis {
  color: #dc2626;
  font-weight: 600;
}

.bill-phone {
  margin-left: 6px;
  font-size: 12px;
  color: #6b7280;
}
</style>
