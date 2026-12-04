<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Delete, Minus, Plus, Search } from '@element-plus/icons-vue'
import { fetchMembers } from '../api/member'
import { fetchCategories, fetchProducts } from '../api/product'
import { submitCashPayment, submitMemberPayment } from '../api/pos'
import type { Category, Member, Product } from '../api/types'
import { useCartStore } from '../stores/cart'

const cart = useCartStore()

const categories = ref<Category[]>([])
const products = ref<Product[]>([])
const activeCategoryId = ref<number | undefined>(undefined)
const keyword = ref('')
const loading = ref(false)

const payDialogVisible = ref(false)
const paySubmitting = ref(false)
const memberOptions = ref<Member[]>([])
const memberLoading = ref(false)
const selectedMemberId = ref<number | undefined>(undefined)
const selectedMember = ref<Member | null>(null)
const payType = ref<'BALANCE' | 'CASH' | 'MIXED'>('BALANCE')
const balanceAmount = ref(0)
const cashAmount = ref(0)

const cashDialogVisible = ref(false)
const cashSubmitting = ref(false)
const cashReceived = ref(0)

const totalAmountText = computed(() => cart.totalAmount.toFixed(2))
const subtotal = computed(() => round2(cart.totalAmount))
const memberDiscount = computed(() =>
  selectedMember.value?.discount == null ? 1 : Number(selectedMember.value.discount),
)
const payableAmount = computed(() => round2(subtotal.value * memberDiscount.value))
const memberBalance = computed(() => Number(selectedMember.value?.balance ?? 0))
const memberCashChange = computed(() =>
  payType.value === 'CASH' ? Math.max(0, round2(cashAmount.value - payableAmount.value)) : 0,
)
const mixedCash = computed(() => Math.max(0, round2(payableAmount.value - balanceAmount.value)))
const cashPayable = computed(() => round2(cart.totalAmount))
const ordinaryCashChange = computed(() => Math.max(0, round2(cashReceived.value - cashPayable.value)))
const canSubmitCash = computed(() => cart.items.length > 0 && cashReceived.value >= cashPayable.value)
const canSubmitPayment = computed(() => {
  if (!selectedMember.value || cart.items.length === 0) {
    return false
  }
  if (payType.value === 'BALANCE') {
    return memberBalance.value >= payableAmount.value
  }
  if (payType.value === 'CASH') {
    return cashAmount.value >= payableAmount.value
  }
  return balanceAmount.value > 0
    && balanceAmount.value <= memberBalance.value
    && balanceAmount.value <= payableAmount.value
})

function round2(value: number) {
  return Math.round(value * 100) / 100
}

async function loadCategories() {
  try {
    categories.value = await fetchCategories()
  } catch {
    categories.value = []
  }
}

async function loadProducts() {
  loading.value = true
  try {
    const result = await fetchProducts({
      page: 1,
      size: 200,
      keyword: keyword.value.trim() || undefined,
      categoryId: activeCategoryId.value,
    })
    products.value = result.records.filter((item) => item.status === 1)
  } catch {
    products.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadCategories()
  void loadProducts()
})

function selectCategory(id?: number) {
  activeCategoryId.value = id
  void loadProducts()
}

function handleSearch() {
  void loadProducts()
}

function addToCart(product: Product) {
  if (product.stock <= 0) {
    ElMessage.warning('该商品库存不足')
    return
  }
  cart.addProduct(product)
}

function handleCheckout() {
  if (cart.items.length === 0) {
    ElMessage.warning('购物车为空')
    return
  }
  cashReceived.value = round2(cart.totalAmount)
  cashDialogVisible.value = true
}

async function confirmCashPayment() {
  if (!canSubmitCash.value) {
    ElMessage.warning('现金收款金额不足')
    return
  }

  cashSubmitting.value = true
  try {
    const result = await submitCashPayment({
      items: cart.items.map((item) => ({ productId: item.productId, quantity: item.quantity })),
      cashAmount: round2(cashReceived.value),
    })
    ElMessage.success(
      `支付成功，账单 ${result.billNo}` + (result.cashChange > 0 ? `，找零 ¥${result.cashChange.toFixed(2)}` : ''),
    )
    cashDialogVisible.value = false
    cart.clear()
    void loadProducts()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    cashSubmitting.value = false
  }
}

async function searchMembers(query: string) {
  memberLoading.value = true
  try {
    const result = await fetchMembers({
      page: 1,
      size: 20,
      keyword: query.trim() || undefined,
    })
    const selected = selectedMember.value
    memberOptions.value = result.records
    if (selected && !memberOptions.value.some((item) => item.id === selected.id)) {
      memberOptions.value = [selected, ...memberOptions.value]
    }
  } catch {
    memberOptions.value = []
  } finally {
    memberLoading.value = false
  }
}

function handleMemberChange(id?: number) {
  selectedMember.value = memberOptions.value.find((item) => item.id === id) ?? null
  if (!selectedMember.value) {
    balanceAmount.value = 0
    cashAmount.value = 0
    return
  }
  payType.value = memberBalance.value >= payableAmount.value ? 'BALANCE' : 'CASH'
  applyPayType()
}

function openMemberPayment() {
  if (cart.items.length === 0) {
    ElMessage.warning('购物车为空')
    return
  }
  selectedMemberId.value = undefined
  selectedMember.value = null
  payType.value = 'BALANCE'
  balanceAmount.value = 0
  cashAmount.value = 0
  payDialogVisible.value = true
  void searchMembers('')
}

function applyPayType() {
  if (payType.value === 'BALANCE') {
    balanceAmount.value = payableAmount.value
    cashAmount.value = 0
  } else if (payType.value === 'CASH') {
    balanceAmount.value = 0
    cashAmount.value = payableAmount.value
  } else {
    balanceAmount.value = Math.min(memberBalance.value, payableAmount.value)
    cashAmount.value = mixedCash.value
  }
}

function handlePayTypeChange() {
  applyPayType()
}

async function submitPayment() {
  if (!selectedMember.value) {
    ElMessage.warning('请选择会员')
    return
  }
  if (!canSubmitPayment.value) {
    ElMessage.warning('支付金额不正确，请检查余额或现金')
    return
  }

  const balancePaid = payType.value === 'BALANCE'
    ? payableAmount.value
    : payType.value === 'MIXED' ? balanceAmount.value : 0
  const cashPaid = payType.value === 'CASH'
    ? cashAmount.value
    : payType.value === 'MIXED' ? mixedCash.value : 0

  paySubmitting.value = true
  try {
    const result = await submitMemberPayment({
      memberId: selectedMember.value.id,
      items: cart.items.map((item) => ({ productId: item.productId, quantity: item.quantity })),
      payType: payType.value,
      balanceAmount: round2(balancePaid),
      cashAmount: round2(cashPaid),
    })
    ElMessage.success(
      `支付成功，账单 ${result.billNo}` + (result.cashChange > 0 ? `，找零 ¥${result.cashChange.toFixed(2)}` : ''),
    )
    payDialogVisible.value = false
    cart.clear()
    void loadProducts()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    paySubmitting.value = false
  }
}
</script>

<template>
  <div class="pos-layout">
    <section class="panel category-panel">
      <div class="panel-title">商品分类</div>
      <button
        class="category-item"
        :class="{ active: activeCategoryId === undefined }"
        @click="selectCategory(undefined)"
      >
        全部商品
      </button>
      <button
        v-for="item in categories"
        :key="item.id"
        class="category-item"
        :class="{ active: activeCategoryId === item.id }"
        @click="selectCategory(item.id)"
      >
        {{ item.name }}
      </button>
    </section>

    <section class="panel product-panel">
      <div class="product-toolbar">
        <el-input
          v-model="keyword"
          placeholder="输入商品名称 / 编码搜索"
          clearable
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </div>

      <div v-loading="loading" class="product-grid">
        <button
          v-for="product in products"
          :key="product.id"
          class="product-card"
          :disabled="product.stock <= 0"
          @click="addToCart(product)"
        >
          <div class="product-name">{{ product.name }}</div>
          <div class="product-meta">
            <span class="product-price">¥{{ Number(product.salePrice).toFixed(2) }}</span>
            <el-tag size="small" :type="product.stock <= product.warningStock ? 'danger' : 'info'" effect="plain">
              库存 {{ product.stock }}
            </el-tag>
          </div>
          <div class="product-sku">{{ product.sku }}</div>
        </button>

        <el-empty v-if="!loading && products.length === 0" description="暂无商品，请先在商品管理中维护" class="empty" />
      </div>
    </section>

    <section class="panel cart-panel">
      <div class="cart-header">
        <div class="panel-title">购物车</div>
        <div class="cart-actions">
          <span class="cart-count">{{ cart.totalQuantity }} 件</span>
          <el-button link type="danger" @click="cart.clear()">清空</el-button>
        </div>
      </div>

      <div class="cart-list">
        <el-empty v-if="cart.items.length === 0" description="点击左侧商品加入购物车" :image-size="80" />
        <div v-for="item in cart.items" :key="item.productId" class="cart-item">
          <div class="cart-item-main">
            <div class="cart-item-name">{{ item.name }}</div>
            <div class="cart-item-price">¥{{ item.unitPrice.toFixed(2) }}</div>
          </div>
          <div class="cart-item-controls">
            <el-button circle size="small" :icon="Minus" @click="cart.decrease(item.productId)" />
            <span class="quantity">{{ item.quantity }}</span>
            <el-button circle size="small" :icon="Plus" @click="cart.increase(item.productId)" />
            <el-button circle size="small" type="danger" plain :icon="Delete" @click="cart.remove(item.productId)" />
          </div>
        </div>
      </div>

      <div class="cart-footer">
        <div class="total-row">
          <span>合计</span>
          <span class="total-amount money">¥{{ totalAmountText }}</span>
        </div>
        <div class="checkout-actions">
          <el-button type="primary" size="large" class="checkout" @click="openMemberPayment">会员支付</el-button>
          <el-button size="large" class="checkout" @click="handleCheckout">普通结算</el-button>
        </div>
        <div class="checkout-hint">会员支付支持余额 / 现金 / 混合；普通结算按原价现金收款</div>
      </div>
    </section>
  </div>

  <el-dialog v-model="payDialogVisible" title="会员支付" width="540px" destroy-on-close>
    <el-form label-width="90px">
      <el-form-item label="选择会员">
        <el-select
          v-model="selectedMemberId"
          filterable
          remote
          clearable
          :remote-method="searchMembers"
          :loading="memberLoading"
          placeholder="输入姓名或手机号搜索"
          style="width: 100%"
          @change="handleMemberChange"
        >
          <el-option
            v-for="item in memberOptions"
            :key="item.id"
            :label="`${item.name}（${item.phone}）${item.memberType === 'PREMIUM' ? ' · 高级会员' : ''}`"
            :value="item.id"
          />
        </el-select>
      </el-form-item>

      <template v-if="selectedMember">
        <div class="member-summary">
          <span>{{ selectedMember.name }}</span>
          <span>{{ selectedMember.phone }}</span>
          <span>余额 ¥{{ memberBalance.toFixed(2) }}</span>
          <span>优惠 {{ selectedMember.discount === null ? '无' : Number(selectedMember.discount).toFixed(2) }}</span>
        </div>

        <div class="amount-lines">
          <div><span>商品合计</span><span>¥{{ subtotal.toFixed(2) }}</span></div>
          <div><span>会员折扣</span><span>{{ memberDiscount.toFixed(2) }}</span></div>
          <div class="payable"><span>应收金额</span><span>¥{{ payableAmount.toFixed(2) }}</span></div>
        </div>

        <el-form-item label="支付方式">
          <el-radio-group v-model="payType" @change="handlePayTypeChange">
            <el-radio-button value="BALANCE" :disabled="memberBalance < payableAmount">余额支付</el-radio-button>
            <el-radio-button value="CASH">现金支付</el-radio-button>
            <el-radio-button value="MIXED" :disabled="memberBalance <= 0">余额+现金</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-alert
          v-if="payType === 'BALANCE' && memberBalance < payableAmount"
          type="warning"
          :closable="false"
          show-icon
          title="会员余额不足，请选择现金支付或余额+现金"
          class="pay-alert"
        />

        <el-form-item v-if="payType === 'BALANCE'" label="余额支付">
          <el-input :model-value="`¥${payableAmount.toFixed(2)}`" disabled />
        </el-form-item>

        <template v-if="payType === 'CASH'">
          <el-form-item label="现金收款">
            <el-input-number
              v-model="cashAmount"
              :min="0"
              :precision="2"
              :step="10"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="找零">
            <el-input :model-value="`¥${memberCashChange.toFixed(2)}`" disabled />
          </el-form-item>
        </template>

        <template v-if="payType === 'MIXED'">
          <el-form-item label="余额支付">
            <el-input-number
              v-model="balanceAmount"
              :min="0"
              :max="Math.min(memberBalance, payableAmount)"
              :precision="2"
              :step="1"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="现金支付">
            <el-input :model-value="`¥${mixedCash.toFixed(2)}`" disabled />
          </el-form-item>
        </template>
      </template>
    </el-form>

    <template #footer>
      <el-button @click="payDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="paySubmitting" :disabled="!canSubmitPayment" @click="submitPayment">
        确认支付
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="cashDialogVisible" title="普通结算" width="440px" destroy-on-close>
    <el-form label-width="90px">
      <el-form-item label="商品合计">
        <el-input :model-value="`¥${cashPayable.toFixed(2)}`" disabled />
      </el-form-item>
      <el-form-item label="应收金额">
        <el-input :model-value="`¥${cashPayable.toFixed(2)}`" disabled />
      </el-form-item>
      <el-form-item label="现金收款">
        <el-input-number
          v-model="cashReceived"
          :min="0"
          :precision="2"
          :step="10"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="找零">
        <el-input :model-value="`¥${ordinaryCashChange.toFixed(2)}`" disabled />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="cashDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="cashSubmitting" :disabled="!canSubmitCash" @click="confirmCashPayment">
        确认收款
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.pos-layout {
  display: grid;
  grid-template-columns: 170px minmax(0, 1fr) 360px;
  gap: 16px;
  min-height: calc(100vh - 140px);
}

.panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 16px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
}

.panel-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}

.category-panel {
  gap: 8px;
}

.category-item {
  width: 100%;
  padding: 10px 12px;
  text-align: left;
  font-size: 14px;
  color: #374151;
  background: #f9fafb;
  border: 1px solid transparent;
  border-radius: 8px;
  cursor: pointer;
}

.category-item:hover {
  background: #f0fdf4;
}

.category-item.active {
  color: #15803d;
  background: #f0fdf4;
  border-color: #86efac;
  font-weight: 600;
}

.product-toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 12px;
  align-content: start;
  overflow: auto;
}

.product-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px;
  text-align: left;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.product-card:hover:not(:disabled) {
  border-color: #86efac;
  box-shadow: 0 4px 12px rgba(22, 163, 74, 0.08);
}

.product-card:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.product-name {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
  min-height: 38px;
}

.product-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.product-price {
  font-size: 16px;
  font-weight: 700;
  color: #dc2626;
}

.product-sku {
  font-size: 12px;
  color: #9ca3af;
}

.empty {
  grid-column: 1 / -1;
}

.cart-panel {
  gap: 12px;
}

.cart-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cart-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cart-count {
  font-size: 12px;
  color: #6b7280;
}

.cart-list {
  flex: 1;
  min-height: 0;
  overflow: auto;
  border-top: 1px solid #f3f4f6;
  border-bottom: 1px solid #f3f4f6;
}

.cart-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed #f3f4f6;
}

.cart-item:last-child {
  border-bottom: none;
}

.cart-item-main {
  min-width: 0;
}

.cart-item-name {
  font-size: 13px;
  color: #111827;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cart-item-price {
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
}

.cart-item-controls {
  display: flex;
  align-items: center;
  gap: 4px;
}

.quantity {
  min-width: 24px;
  text-align: center;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}

.cart-footer {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.total-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: 14px;
  color: #374151;
}

.total-amount {
  font-size: 26px;
  font-weight: 700;
  color: #dc2626;
}

.checkout {
  width: 100%;
}

.checkout-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.checkout-actions .el-button {
  width: 100%;
  margin-left: 0;
}

.checkout-hint {
  text-align: center;
  font-size: 12px;
  color: #9ca3af;
}

.member-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin-bottom: 14px;
  padding: 10px 12px;
  font-size: 13px;
  color: #4b5563;
  background: #f9fafb;
  border-radius: 8px;
}

.amount-lines {
  margin-bottom: 14px;
  padding: 0 4px;
  font-size: 13px;
  color: #4b5563;
}

.amount-lines > div {
  display: flex;
  justify-content: space-between;
  padding: 3px 0;
}

.amount-lines .payable {
  margin-top: 4px;
  padding-top: 8px;
  border-top: 1px dashed #e5e7eb;
  font-size: 15px;
  font-weight: 600;
  color: #dc2626;
}

.pay-alert {
  margin-bottom: 14px;
}

@media (max-width: 1200px) {
  .pos-layout {
    grid-template-columns: 150px minmax(0, 1fr) 320px;
  }
}
</style>
