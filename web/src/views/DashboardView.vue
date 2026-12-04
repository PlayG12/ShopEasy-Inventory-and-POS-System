<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Goods, Refresh, ShoppingCart } from '@element-plus/icons-vue'
import { fetchInventorySummary } from '../api/inventory'
import { fetchReportOverview } from '../api/report'
import { fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { InventorySummary, ReportOverview, Store } from '../api/types'

const router = useRouter()
const auth = useAuthStore()

const stores = ref<Store[]>([])
const storeFilter = ref(0)
const loading = ref(false)
const report = ref<ReportOverview | null>(null)
const inventory = ref<InventorySummary>({
  productCount: 0,
  totalStock: 0,
  warningCount: 0,
  todayOutbound: 0,
})
const lastUpdated = ref('')
const canUsePos = computed(() => !auth.isAdmin)

let timer: number | undefined

const stats = computed(() => [
  { label: '今日销售额', value: money(report.value?.summary.todaySales), hint: '已完成支付的账单' },
  { label: '今日订单数', value: String(report.value?.summary.todayOrders ?? 0), hint: '含普通与会员结算' },
  { label: '今日客单价', value: money(report.value?.summary.todayAvg), hint: '今日销售额 / 订单数' },
  { label: '本月销售额', value: money(report.value?.summary.monthSales), hint: `本月 ${report.value?.summary.monthOrders ?? 0} 单` },
  { label: '库存预警', value: String(inventory.value.warningCount), hint: `商品总数 ${inventory.value.productCount}` },
  { label: '库存总量', value: String(inventory.value.totalStock), hint: `今日出库 ${inventory.value.todayOutbound}` },
])

const trendMax = computed(() =>
  Math.max(1, ...(report.value?.trend.map((item) => Number(item.salesAmount)) ?? [0])),
)

const topProducts = computed(() => (report.value?.productRanking ?? []).slice(0, 5))
const cashierRanking = computed(() => report.value?.cashierRanking ?? [])

function money(value: number | null | undefined) {
  return `¥${Number(value ?? 0).toFixed(2)}`
}

function formatDate(value: string) {
  return value?.slice(5) ?? ''
}

function formatClock() {
  return new Intl.DateTimeFormat('zh-CN', { hour12: false, timeStyle: 'medium' }).format(new Date())
}

function lastDaysRange(days: number): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - days + 1)
  return [formatDay(start), formatDay(end)]
}

function formatDay(date: Date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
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

async function loadDashboard() {
  loading.value = true
  try {
    const storeId = auth.isAdmin && storeFilter.value !== 0 ? storeFilter.value : undefined
    const [startDate, endDate] = lastDaysRange(7)
    const [reportData, inventoryData] = await Promise.all([
      fetchReportOverview({ storeId, startDate, endDate }),
      fetchInventorySummary(storeId),
    ])
    report.value = reportData
    inventory.value = inventoryData
    lastUpdated.value = formatClock()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

function handleStoreChange() {
  void loadDashboard()
}

onMounted(() => {
  void loadStores()
  void loadDashboard()
  timer = window.setInterval(() => {
    void loadDashboard()
  }, 30_000)
})

onUnmounted(() => {
  if (timer) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div class="realtime">
        <el-tag type="success" effect="plain">数据实时更新</el-tag>
        <span class="realtime-text">
          {{ lastUpdated ? `最后更新 ${lastUpdated}，每 30 秒自动刷新` : '正在加载数据…' }}
        </span>
      </div>
      <div class="header-actions">
        <el-select
          v-if="auth.isAdmin"
          v-model="storeFilter"
          style="width: 190px"
          @change="handleStoreChange"
        >
          <el-option label="全部门店（汇总）" :value="0" />
          <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button :icon="Refresh" :loading="loading" @click="loadDashboard">刷新</el-button>
        <el-button v-if="canUsePos" type="primary" :icon="ShoppingCart" @click="router.push('/pos')">
          收银台
        </el-button>
        <el-button :icon="Goods" @click="router.push('/products')">商品管理</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div v-for="item in stats" :key="item.label" class="stat-card">
        <div class="stat-label">{{ item.label }}</div>
        <div class="stat-value">{{ item.value }}</div>
        <div class="stat-hint">{{ item.hint }}</div>
      </div>
    </div>

    <div class="chart-grid">
      <el-card shadow="never" class="business-card" v-loading="loading">
        <template #header>
          <span class="card-title">近 7 天销售趋势</span>
        </template>
        <div class="trend-list">
          <div v-for="item in report?.trend ?? []" :key="item.date" class="trend-row">
            <span class="trend-date">{{ formatDate(item.date) }}</span>
            <div class="trend-bar">
              <div
                class="trend-bar-inner"
                :style="{ width: `${Math.round((Number(item.salesAmount) / trendMax) * 100)}%` }"
              />
            </div>
            <span class="trend-amount">{{ money(item.salesAmount) }}</span>
            <span class="trend-orders">{{ item.orderCount }} 单</span>
          </div>
        </div>
      </el-card>

      <el-card shadow="never" class="business-card" v-loading="loading">
        <template #header>
          <span class="card-title">商品销量排行</span>
        </template>
        <el-table :data="topProducts" size="small">
          <el-table-column prop="productName" label="商品" min-width="130" show-overflow-tooltip />
          <el-table-column prop="quantity" label="销量" width="70" align="center" />
          <el-table-column label="销售额" width="100" align="right">
            <template #default="{ row }">{{ money(row.salesAmount) }}</template>
          </el-table-column>
          <template #empty>
            <span class="empty-text">暂无销售数据</span>
          </template>
        </el-table>
      </el-card>
    </div>

    <el-card shadow="never" class="business-card" v-loading="loading">
      <template #header>
        <span class="card-title">收银员对账</span>
      </template>
      <el-table :data="cashierRanking" stripe>
        <el-table-column label="收银员" width="200">
          <template #default="{ row }">{{ row.cashierName || '—' }}（{{ row.cashierNo || '—' }}）</template>
        </el-table-column>
        <el-table-column prop="orderCount" label="订单数" width="110" align="center" />
        <el-table-column label="销售额" width="150" align="right">
          <template #default="{ row }">{{ money(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column label="现金收款" width="150" align="right">
          <template #default="{ row }">{{ money(row.cashAmount) }}</template>
        </el-table-column>
        <el-table-column label="余额收款" width="150" align="right">
          <template #default="{ row }">{{ money(row.balanceAmount) }}</template>
        </el-table-column>
        <template #empty>
          <span class="empty-text">暂无账单数据</span>
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.realtime {
  display: flex;
  align-items: center;
  gap: 10px;
}

.realtime-text {
  font-size: 12px;
  color: #9ca3af;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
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

.stat-hint {
  margin-top: 6px;
  font-size: 12px;
  color: #9ca3af;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 16px;
}

.card-title {
  font-weight: 600;
}

.trend-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.trend-row {
  display: grid;
  grid-template-columns: 52px 1fr 88px 52px;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.trend-date {
  color: #6b7280;
}

.trend-bar {
  height: 10px;
  background: #f3f4f6;
  border-radius: 999px;
  overflow: hidden;
}

.trend-bar-inner {
  height: 100%;
  background: linear-gradient(90deg, #16a34a, #22c55e);
  border-radius: 999px;
}

.trend-amount {
  text-align: right;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.trend-orders {
  color: #9ca3af;
  text-align: right;
}

.empty-text {
  color: #9ca3af;
  font-size: 13px;
}

@media (max-width: 1200px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
