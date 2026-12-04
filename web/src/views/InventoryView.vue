<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { fetchInventorySummary, fetchStockMovements } from '../api/inventory'
import { fetchProducts } from '../api/product'
import { fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { InventorySummary, Product, StockMovement, Store } from '../api/types'

const auth = useAuthStore()

const stores = ref<Store[]>([])
const storeFilter = ref(0)
const activeTab = ref('movements')

const summary = ref<InventorySummary>({
  productCount: 0,
  totalStock: 0,
  warningCount: 0,
  todayOutbound: 0,
})

const type = ref<string | undefined>(undefined)
const keyword = ref('')
const dateRange = ref<[string, string] | null>(null)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const movements = ref<StockMovement[]>([])
const total = ref(0)

const stockKeyword = ref('')
const stockPage = ref(1)
const stockPageSize = ref(10)
const stockLoading = ref(false)
const products = ref<Product[]>([])
const productTotal = ref(0)

const effectiveStoreId = computed(() =>
  auth.isAdmin && storeFilter.value !== 0 ? storeFilter.value : undefined,
)

const typeOptions = [
  { value: 'SALE_OUT', label: '销售出库' },
  { value: 'PURCHASE_IN', label: '采购入库' },
  { value: 'ADJUST', label: '盘点调整' },
  { value: 'RETURN_IN', label: '退货入库' },
  { value: 'RETURN_OUT', label: '退货出库' },
]

function typeLabel(value: string) {
  return typeOptions.find((item) => item.value === value)?.label ?? value
}

function typeTag(value: string): 'success' | 'warning' | 'danger' | 'info' {
  if (value === 'SALE_OUT') {
    return 'danger'
  }
  if (value === 'PURCHASE_IN') {
    return 'success'
  }
  if (value === 'ADJUST') {
    return 'warning'
  }
  return 'info'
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

async function loadSummary() {
  try {
    summary.value = await fetchInventorySummary(effectiveStoreId.value)
  } catch {
    summary.value = { productCount: 0, totalStock: 0, warningCount: 0, todayOutbound: 0 }
  }
}

async function loadMovements() {
  loading.value = true
  try {
    const result = await fetchStockMovements({
      page: page.value,
      size: pageSize.value,
      storeId: effectiveStoreId.value,
      type: type.value,
      keyword: keyword.value.trim() || undefined,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
    })
    movements.value = result.records
    total.value = result.total
  } catch {
    movements.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadProducts() {
  stockLoading.value = true
  try {
    const result = await fetchProducts({
      page: stockPage.value,
      size: stockPageSize.value,
      keyword: stockKeyword.value.trim() || undefined,
      storeId: effectiveStoreId.value,
    })
    products.value = result.records
    productTotal.value = result.total
  } catch {
    products.value = []
    productTotal.value = 0
  } finally {
    stockLoading.value = false
  }
}

function refreshAll() {
  void loadSummary()
  void loadMovements()
  void loadProducts()
}

onMounted(() => {
  void loadStores()
  refreshAll()
})

function handleStoreChange() {
  page.value = 1
  stockPage.value = 1
  refreshAll()
}

function handleSearch() {
  page.value = 1
  void loadSummary()
  void loadMovements()
}

function handleReset() {
  type.value = undefined
  keyword.value = ''
  dateRange.value = null
  page.value = 1
  void loadSummary()
  void loadMovements()
}

function handlePageChange(value: number) {
  page.value = value
  void loadMovements()
}

function handleStockSearch() {
  stockPage.value = 1
  void loadProducts()
}

function handleStockReset() {
  stockKeyword.value = ''
  stockPage.value = 1
  void loadProducts()
}

function handleStockPage(value: number) {
  stockPage.value = value
  void loadProducts()
}
</script>

<template>
  <div class="page">
    <div class="inventory-stats">
      <div class="stat-card">
        <div class="stat-label">商品数</div>
        <div class="stat-value">{{ summary.productCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">库存总量</div>
        <div class="stat-value">{{ summary.totalStock }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">库存预警</div>
        <div class="stat-value warning">{{ summary.warningCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日出库</div>
        <div class="stat-value">{{ summary.todayOutbound }}</div>
      </div>
    </div>

    <el-card shadow="never" class="business-card">
      <div v-if="auth.isAdmin" class="store-bar">
        <el-form inline @submit.prevent>
          <el-form-item label="门店">
            <el-select v-model="storeFilter" style="width: 200px" @change="handleStoreChange">
              <el-option label="全部门店（汇总）" :value="0" />
              <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
      <div v-else class="store-bar">
        <el-tag type="success" effect="plain">当前门店：{{ auth.user?.storeName || '—' }}</el-tag>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="出入库流水" name="movements">
          <el-form inline @submit.prevent>
            <el-form-item label="类型">
              <el-select v-model="type" placeholder="全部类型" clearable style="width: 140px">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="商品">
              <el-input
                v-model="keyword"
                placeholder="商品名称 / 编码"
                clearable
                :prefix-icon="Search"
                style="width: 220px"
                @keyup.enter="handleSearch"
              />
            </el-form-item>
            <el-form-item label="日期">
              <el-date-picker
                v-model="dateRange"
                type="daterange"
                value-format="YYYY-MM-DD"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                style="width: 260px"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
              <el-button :icon="Refresh" @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="loading" :data="movements" stripe>
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column v-if="auth.isAdmin" prop="storeName" label="门店" width="130" />
            <el-table-column prop="productName" label="商品名称" min-width="170" show-overflow-tooltip />
            <el-table-column prop="sku" label="商品编码" width="140">
              <template #default="{ row }">{{ row.sku || '—' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="typeTag(row.type)" effect="plain">{{ typeLabel(row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="变动数量" width="110" align="right">
              <template #default="{ row }">
                <span :class="row.quantity >= 0 ? 'qty-in' : 'qty-out'">
                  {{ row.quantity > 0 ? '+' : '' }}{{ row.quantity }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="balanceAfter" label="变动后库存" width="120" align="right" />
            <el-table-column prop="referenceNo" label="关联单号" width="190">
              <template #default="{ row }">{{ row.referenceNo || '—' }}</template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip>
              <template #default="{ row }">{{ row.remark || '—' }}</template>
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
        </el-tab-pane>

        <el-tab-pane label="当前库存" name="stock">
          <el-form inline @submit.prevent>
            <el-form-item label="商品">
              <el-input
                v-model="stockKeyword"
                placeholder="商品名称 / 编码"
                clearable
                :prefix-icon="Search"
                style="width: 240px"
                @keyup.enter="handleStockSearch"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="handleStockSearch">查询</el-button>
              <el-button :icon="Refresh" @click="handleStockReset">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="stockLoading" :data="products" stripe>
            <el-table-column prop="name" label="商品名称" min-width="170" show-overflow-tooltip />
            <el-table-column prop="sku" label="商品编码" width="140" />
            <el-table-column v-if="auth.isAdmin" prop="storeName" label="门店" width="130" />
            <el-table-column prop="categoryName" label="分类" width="110" />
            <el-table-column prop="unit" label="单位" width="80" />
            <el-table-column label="当前库存" width="110" align="right">
              <template #default="{ row }">
                <span :class="row.stock <= row.warningStock ? 'stock-warning' : 'stock-normal'">
                  {{ row.stock }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="warningStock" label="预警值" width="100" align="right" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.stock <= row.warningStock ? 'danger' : 'success'" effect="plain">
                  {{ row.stock <= row.warningStock ? '库存预警' : '正常' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="productTotal"
              :current-page="stockPage"
              :page-size="stockPageSize"
              @current-change="handleStockPage"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<style scoped>
.inventory-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  padding: 18px 20px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
}

.stat-value {
  margin-top: 10px;
  font-size: 26px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.stat-value.warning {
  color: #dc2626;
}

.store-bar {
  margin-bottom: 4px;
}

.qty-in {
  color: #16a34a;
  font-weight: 600;
}

.qty-out {
  color: #dc2626;
  font-weight: 600;
}

.stock-normal {
  color: #16a34a;
  font-weight: 600;
}

.stock-warning {
  color: #dc2626;
  font-weight: 600;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

@media (max-width: 1100px) {
  .inventory-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
