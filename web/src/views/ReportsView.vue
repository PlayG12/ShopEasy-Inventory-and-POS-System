<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { fetchReportOverview } from '../api/report'
import { fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { ReportOverview, Store } from '../api/types'

const auth = useAuthStore()

const stores = ref<Store[]>([])
const storeFilter = ref(0)
const dateRange = ref<[string, string] | null>(defaultRange())
const loading = ref(false)
const report = ref<ReportOverview | null>(null)

function formatDate(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function defaultRange(): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - 6)
  return [formatDate(start), formatDate(end)]
}

const trendMax = computed(() => {
  if (!report.value || report.value.trend.length === 0) {
    return 1
  }
  return Math.max(1, ...report.value.trend.map((item) => Number(item.salesAmount)))
})

const summaryCards = computed(() => {
  if (!report.value) {
    return []
  }
  const summary = report.value.summary
  return [
    { label: '今日销售额', value: money(summary.todaySales), hint: `${summary.todayOrders} 单` },
    { label: '今日订单数', value: String(summary.todayOrders), hint: '已完成支付' },
    { label: '今日客单价', value: money(summary.todayAvg), hint: '销售额 / 订单数' },
    { label: '本周销售额', value: money(summary.weekSales), hint: `${summary.weekOrders} 单` },
    { label: '本月销售额', value: money(summary.monthSales), hint: `${summary.monthOrders} 单` },
    { label: '区间毛利', value: money(summary.rangeProfit), hint: `区间销售 ${money(summary.rangeSales)}` },
  ]
})

function money(value: number | null | undefined) {
  return `¥${Number(value ?? 0).toFixed(2)}`
}

function trendPercent(amount: number) {
  return Math.min(100, Math.round((Number(amount) / trendMax.value) * 100))
}

function profitRate(item: { salesAmount: number; profit: number }) {
  if (!Number(item.salesAmount)) {
    return '—'
  }
  return `${((Number(item.profit) / Number(item.salesAmount)) * 100).toFixed(1)}%`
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

async function loadReport() {
  loading.value = true
  try {
    report.value = await fetchReportOverview({
      storeId: auth.isAdmin && storeFilter.value !== 0 ? storeFilter.value : undefined,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
    })
  } catch {
    report.value = null
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  void loadReport()
}

function handleReset() {
  storeFilter.value = 0
  dateRange.value = defaultRange()
  void loadReport()
}

onMounted(() => {
  void loadStores()
  void loadReport()
})
</script>

<template>
  <div class="page">
    <el-card shadow="never" class="business-card">
      <el-form inline @submit.prevent>
        <el-form-item v-if="auth.isAdmin" label="门店">
          <el-select v-model="storeFilter" style="width: 200px">
            <el-option label="全部门店（汇总）" :value="0" />
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="统计区间">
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
    </el-card>

    <div v-loading="loading" class="report-body">
      <template v-if="report">
        <div class="report-stats">
          <div v-for="card in summaryCards" :key="card.label" class="stat-card">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-hint">{{ card.hint }}</div>
          </div>
        </div>

        <el-card shadow="never" class="business-card">
          <template #header>
            <span class="card-title">销售趋势</span>
          </template>
          <el-table :data="report.trend" stripe>
            <el-table-column prop="date" label="日期" width="130" />
            <el-table-column prop="orderCount" label="订单数" width="100" align="center" />
            <el-table-column label="销售额" width="140" align="right">
              <template #default="{ row }">{{ money(row.salesAmount) }}</template>
            </el-table-column>
            <el-table-column label="占比" min-width="220">
              <template #default="{ row }">
                <el-progress :percentage="trendPercent(row.salesAmount)" :show-text="false" :stroke-width="10" />
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card
          v-if="auth.isAdmin && storeFilter === 0 && report.storeRanking.length > 0"
          shadow="never"
          class="business-card"
        >
          <template #header>
            <span class="card-title">门店经营汇总</span>
          </template>
          <el-table :data="report.storeRanking" stripe>
            <el-table-column prop="storeName" label="门店" min-width="160" />
            <el-table-column prop="orderCount" label="订单数" width="110" align="center" />
            <el-table-column label="销售额" width="150" align="right">
              <template #default="{ row }">{{ money(row.salesAmount) }}</template>
            </el-table-column>
            <el-table-column label="毛利" width="150" align="right">
              <template #default="{ row }">
                <span :class="Number(row.profit) >= 0 ? 'profit-up' : 'profit-down'">
                  {{ money(row.profit) }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <div class="report-grid">
          <el-card shadow="never" class="business-card">
            <template #header>
              <span class="card-title">商品销量与毛利排行</span>
            </template>
            <el-table :data="report.productRanking" stripe>
              <el-table-column type="index" label="#" width="55" />
              <el-table-column prop="productName" label="商品" min-width="150" show-overflow-tooltip />
              <el-table-column prop="quantity" label="销量" width="80" align="right" />
              <el-table-column label="销售额" width="110" align="right">
                <template #default="{ row }">{{ money(row.salesAmount) }}</template>
              </el-table-column>
              <el-table-column label="毛利" width="110" align="right">
                <template #default="{ row }">
                  <span :class="Number(row.profit) >= 0 ? 'profit-up' : 'profit-down'">
                    {{ money(row.profit) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column label="毛利率" width="90" align="right">
                <template #default="{ row }">{{ profitRate(row) }}</template>
              </el-table-column>
            </el-table>
          </el-card>

          <el-card shadow="never" class="business-card">
            <template #header>
              <span class="card-title">收银员对账</span>
            </template>
            <el-table :data="report.cashierRanking" stripe>
              <el-table-column label="收银员" min-width="150">
                <template #default="{ row }">
                  {{ row.cashierName || '—' }}
                  <span class="cashier-no">{{ row.cashierNo }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="orderCount" label="订单数" width="80" align="center" />
              <el-table-column label="销售额" width="110" align="right">
                <template #default="{ row }">{{ money(row.salesAmount) }}</template>
              </el-table-column>
              <el-table-column label="现金" width="110" align="right">
                <template #default="{ row }">{{ money(row.cashAmount) }}</template>
              </el-table-column>
              <el-table-column label="余额" width="110" align="right">
                <template #default="{ row }">{{ money(row.balanceAmount) }}</template>
              </el-table-column>
            </el-table>
          </el-card>
        </div>
      </template>

      <el-empty v-else-if="!loading" description="暂无报表数据" />
    </div>
  </div>
</template>

<style scoped>
.report-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 200px;
}

.report-stats {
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

.report-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 16px;
}

.card-title {
  font-weight: 600;
}

.cashier-no {
  margin-left: 6px;
  font-size: 12px;
  color: #9ca3af;
}

.profit-up {
  color: #16a34a;
  font-weight: 600;
}

.profit-down {
  color: #dc2626;
  font-weight: 600;
}

@media (max-width: 1200px) {
  .report-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .report-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
