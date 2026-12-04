<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadFile, UploadInstance } from 'element-plus'
import { Delete, Plus, Refresh, Search, UploadFilled } from '@element-plus/icons-vue'
import { createPurchase, downloadPurchaseAttachment, fetchPurchases } from '../api/purchase'
import { fetchProducts } from '../api/product'
import { fetchStores } from '../api/store'
import { useAuthStore } from '../stores/auth'
import type { Product, PurchaseOrder, Store } from '../api/types'

interface PurchaseRow {
  productId: number | undefined
  quantity: number
  purchasePrice: number | undefined
}

const auth = useAuthStore()

const stores = ref<Store[]>([])
const storeFilter = ref(0)
const keyword = ref('')
const dateRange = ref<[string, string] | null>(null)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const orders = ref<PurchaseOrder[]>([])
const total = ref(0)

const detailVisible = ref(false)
const activeOrder = ref<PurchaseOrder | null>(null)

const createVisible = ref(false)
const submitting = ref(false)
const createStoreId = ref<number | undefined>(undefined)
const supplier = ref('')
const remark = ref('')
const file = ref<File | null>(null)
const uploadRef = ref<UploadInstance>()
const productLoading = ref(false)
const products = ref<Product[]>([])
const rows = ref<PurchaseRow[]>([emptyRow()])

const effectiveStoreFilter = computed(() =>
  auth.isAdmin && storeFilter.value !== 0 ? storeFilter.value : undefined,
)

const totalAmount = computed(() =>
  round2(rows.value.reduce((sum, row) => sum + rowAmount(row), 0)),
)

function emptyRow(): PurchaseRow {
  return { productId: undefined, quantity: 1, purchasePrice: undefined }
}

function round2(value: number) {
  return Math.round(value * 100) / 100
}

function rowAmount(row: PurchaseRow) {
  if (!row.purchasePrice || !row.quantity) {
    return 0
  }
  return round2(row.purchasePrice * row.quantity)
}

function money(value: number | null | undefined) {
  return `¥${Number(value ?? 0).toFixed(2)}`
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

async function loadOrders() {
  loading.value = true
  try {
    const result = await fetchPurchases({
      page: page.value,
      size: pageSize.value,
      storeId: effectiveStoreFilter.value,
      keyword: keyword.value.trim() || undefined,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
    })
    orders.value = result.records
    total.value = result.total
  } catch {
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadProductOptions() {
  productLoading.value = true
  try {
    const targetStore = auth.isAdmin ? createStoreId.value : auth.user?.storeId ?? undefined
    if (auth.isAdmin && !targetStore) {
      products.value = []
      return
    }
    const result = await fetchProducts({ page: 1, size: 200, storeId: targetStore })
    products.value = result.records
  } catch {
    products.value = []
  } finally {
    productLoading.value = false
  }
}

onMounted(() => {
  void loadStores()
  void loadOrders()
})

function handleSearch() {
  page.value = 1
  void loadOrders()
}

function handleReset() {
  storeFilter.value = 0
  keyword.value = ''
  dateRange.value = null
  page.value = 1
  void loadOrders()
}

function handlePageChange(value: number) {
  page.value = value
  void loadOrders()
}

function openCreate() {
  createStoreId.value = auth.isAdmin ? undefined : (auth.user?.storeId ?? undefined)
  supplier.value = ''
  remark.value = ''
  file.value = null
  uploadRef.value?.clearFiles()
  rows.value = [emptyRow()]
  productOptionsReset()
  createVisible.value = true
  void loadProductOptions()
}

function productOptionsReset() {
  products.value = []
}

function handleCreateStoreChange() {
  rows.value = [emptyRow()]
  void loadProductOptions()
}

function handleProductChange(row: PurchaseRow) {
  const product = products.value.find((item) => item.id === row.productId)
  if (product) {
    row.purchasePrice = Number(product.purchasePrice ?? 0)
    if (!row.quantity) {
      row.quantity = 1
    }
  }
}

function addRow() {
  rows.value.push(emptyRow())
}

function removeRow(index: number) {
  rows.value.splice(index, 1)
  if (rows.value.length === 0) {
    rows.value.push(emptyRow())
  }
}

function handleFileChange(uploadFile: UploadFile) {
  const raw = uploadFile.raw
  if (!raw) {
    return
  }
  if (!raw.name.toLowerCase().endsWith('.pdf')) {
    ElMessage.warning('仅支持上传 PDF 文件')
    uploadRef.value?.clearFiles()
    file.value = null
    return
  }
  if (raw.size > 10 * 1024 * 1024) {
    ElMessage.warning('PDF 文件不能超过 10MB')
    uploadRef.value?.clearFiles()
    file.value = null
    return
  }
  file.value = raw
}

function handleFileRemove() {
  file.value = null
}

function handleCreateClosed() {
  uploadRef.value?.clearFiles()
  file.value = null
}

async function submitCreate() {
  if (auth.isAdmin && !createStoreId.value) {
    ElMessage.warning('请选择入库门店')
    return
  }
  if (!supplier.value.trim()) {
    ElMessage.warning('请输入供应商')
    return
  }
  const items = rows.value.filter((row) => row.productId)
  if (items.length === 0) {
    ElMessage.warning('请至少添加一个商品')
    return
  }
  for (const row of items) {
    if (!row.quantity || row.quantity <= 0) {
      ElMessage.warning('入库数量至少为 1')
      return
    }
    if (row.purchasePrice === undefined || row.purchasePrice < 0) {
      ElMessage.warning('请填写正确的采购单价')
      return
    }
  }

  const formData = new FormData()
  formData.append(
    'data',
    new Blob(
      [
        JSON.stringify({
          storeId: auth.isAdmin ? createStoreId.value : undefined,
          supplier: supplier.value.trim(),
          remark: remark.value.trim() || undefined,
          items: items.map((row) => ({
            productId: row.productId,
            quantity: row.quantity,
            purchasePrice: row.purchasePrice,
          })),
        }),
      ],
      { type: 'application/json' },
    ),
  )
  if (file.value) {
    formData.append('file', file.value)
  }

  submitting.value = true
  try {
    await createPurchase(formData)
    ElMessage.success('采购入库成功，库存已更新')
    createVisible.value = false
    await loadOrders()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

function openDetail(order: PurchaseOrder) {
  activeOrder.value = order
  detailVisible.value = true
}

async function openPdf(order: PurchaseOrder) {
  if (!order.hasAttachment) {
    return
  }
  try {
    const blob = await downloadPurchaseAttachment(order.id)
    const url = URL.createObjectURL(blob)
    window.open(url, '_blank')
    setTimeout(() => URL.revokeObjectURL(url), 60_000)
  } catch {
    ElMessage.error('PDF 打开失败')
  }
}
</script>

<template>
  <div class="page">
    <div class="page-header">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增采购入库</el-button>
    </div>

    <el-card shadow="never" class="business-card">
      <el-form inline @submit.prevent>
        <el-form-item v-if="auth.isAdmin" label="门店">
          <el-select v-model="storeFilter" style="width: 200px" @change="handleSearch">
            <el-option label="全部门店" :value="0" />
            <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="采购单号 / 供应商"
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
    </el-card>

    <el-card shadow="never" class="business-card">
      <el-table v-loading="loading" :data="orders" stripe>
        <el-table-column prop="orderNo" label="采购单号" width="190" />
        <el-table-column prop="createdAt" label="入库时间" width="170" />
        <el-table-column v-if="auth.isAdmin" prop="storeName" label="门店" width="130" />
        <el-table-column prop="supplier" label="供应商" min-width="150" show-overflow-tooltip />
        <el-table-column prop="itemCount" label="商品数" width="90" align="center" />
        <el-table-column label="采购金额" width="120" align="right">
          <template #default="{ row }">{{ money(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column label="PDF" width="110" align="center">
          <template #default="{ row }">
            <el-button v-if="row.hasAttachment" link type="primary" @click="openPdf(row)">查看 PDF</el-button>
            <span v-else class="muted">无</span>
          </template>
        </el-table-column>
        <el-table-column label="经办人" width="150">
          <template #default="{ row }">{{ row.createdByName }}（{{ row.createdByNo }}）</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">明细</el-button>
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

    <el-dialog v-model="detailVisible" title="采购入库明细" width="760px">
      <template v-if="activeOrder">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="采购单号">{{ activeOrder.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="供应商">{{ activeOrder.supplier }}</el-descriptions-item>
          <el-descriptions-item label="入库门店">{{ activeOrder.storeName }}</el-descriptions-item>
          <el-descriptions-item label="采购金额">{{ money(activeOrder.totalAmount) }}</el-descriptions-item>
          <el-descriptions-item label="经办人">
            {{ activeOrder.createdByName }}（{{ activeOrder.createdByNo }}）
          </el-descriptions-item>
          <el-descriptions-item label="入库时间">{{ activeOrder.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">{{ activeOrder.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="activeOrder.items" size="small" border class="detail-table">
          <el-table-column prop="productName" label="商品名称" min-width="170" />
          <el-table-column prop="sku" label="商品编码" width="140" />
          <el-table-column prop="unit" label="单位" width="80" />
          <el-table-column label="采购单价" width="110" align="right">
            <template #default="{ row }">{{ money(row.purchasePrice) }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="80" align="center" />
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }">{{ money(row.amount) }}</template>
          </el-table-column>
        </el-table>

        <div class="detail-footer">
          <span>共 {{ activeOrder.itemCount }} 种商品，合计 {{ money(activeOrder.totalAmount) }}</span>
          <el-button v-if="activeOrder.hasAttachment" type="primary" link @click="openPdf(activeOrder)">
            查看 PDF 附件（{{ activeOrder.attachmentName }}）
          </el-button>
        </div>
      </template>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="createVisible"
      title="新增采购入库"
      width="900px"
      destroy-on-close
      @closed="handleCreateClosed"
    >
      <el-form label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item v-if="auth.isAdmin" label="入库门店" required>
              <el-select
                v-model="createStoreId"
                placeholder="请选择门店"
                style="width: 100%"
                @change="handleCreateStoreChange"
              >
                <el-option v-for="item in stores" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item v-else label="入库门店">
              <el-input :model-value="auth.user?.storeName || '—'" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="供应商" required>
              <el-input v-model="supplier" maxlength="100" placeholder="请输入供应商名称" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="PDF 附件">
          <el-upload
            ref="uploadRef"
            :auto-upload="false"
            :limit="1"
            accept="application/pdf,.pdf"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
          >
            <el-button :icon="UploadFilled">选择 PDF</el-button>
            <template #tip>
              <div class="el-upload__tip">仅支持 PDF，最大 10MB，可选</div>
            </template>
          </el-upload>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="remark" maxlength="255" placeholder="可选" />
        </el-form-item>

        <div class="items-header">
          <span class="items-title">入库商品</span>
          <el-button :icon="Plus" @click="addRow">添加商品</el-button>
        </div>

        <el-table :data="rows" border size="small">
          <el-table-column label="商品" min-width="220">
            <template #default="{ row }">
              <el-select
                v-model="row.productId"
                filterable
                placeholder="选择商品"
                style="width: 100%"
                :loading="productLoading"
                @change="handleProductChange(row)"
              >
                <el-option
                  v-for="item in products"
                  :key="item.id"
                  :label="`${item.name}（${item.sku}）`"
                  :value="item.id"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="采购单价" width="150">
            <template #default="{ row }">
              <el-input-number
                v-model="row.purchasePrice"
                :min="0"
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="单价"
              />
            </template>
          </el-table-column>
          <el-table-column label="数量" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.quantity" :min="1" :precision="0" style="width: 100%" />
            </template>
          </el-table-column>
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }">{{ money(rowAmount(row)) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="70" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" :icon="Delete" @click="removeRow($index)" />
            </template>
          </el-table-column>
          <template #empty>
            <span class="muted">请添加入库商品</span>
          </template>
        </el-table>

        <div class="create-total">
          合计金额：<span class="total-value">{{ money(totalAmount) }}</span>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">确认入库</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.muted {
  color: #9ca3af;
  font-size: 13px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.detail-table {
  margin-top: 16px;
}

.detail-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 12px;
  font-size: 13px;
  color: #374151;
}

.items-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 4px 0 10px;
}

.items-title {
  font-size: 14px;
  font-weight: 600;
}

.create-total {
  margin-top: 14px;
  text-align: right;
  font-size: 14px;
  color: #374151;
}

.total-value {
  color: #dc2626;
  font-size: 18px;
  font-weight: 700;
}
</style>
