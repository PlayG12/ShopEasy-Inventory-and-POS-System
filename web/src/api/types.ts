export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface Category {
  id: number
  name: string
  sort: number
}

export interface Product {
  id: number
  storeId: number
  storeName: string
  sku: string
  barcode: string | null
  name: string
  categoryId: number
  categoryName: string
  unit: string
  purchasePrice: number
  salePrice: number
  stock: number
  warningStock: number
  status: number
  remark: string | null
  createdAt: string
}

export interface ProductPayload {
  storeId: number | null
  sku: string
  barcode?: string
  name: string
  categoryId: number | null
  unit: string
  purchasePrice: number
  salePrice: number
  warningStock: number
  status: number
  remark?: string
}

export interface ProductQuery {
  page: number
  size: number
  keyword?: string
  categoryId?: number
  storeId?: number
}

export interface Role {
  id: number
  code: string
  name: string
  category: string
  builtIn: number
  sort: number
  createdAt: string
}

export interface Store {
  id: number
  name: string
  code: string
  phone: string | null
  address: string | null
  status: number
  createdAt: string
}

export interface OperationLog {
  id: number
  storeId: number
  employeeName: string
  employeeNo: string
  operatorType: string
  module: string
  action: string
  detail: string | null
  createdAt: string
}

export interface Member {
  id: number
  storeId: number
  storeName: string
  memberType: string
  name: string
  phone: string
  balance: number
  discount: number | null
  registeredByName: string
  registeredByNo: string
  createdAt: string
}

export interface MemberPayload {
  name: string
  phone: string
  balance?: number | null
  discount?: number | null
  storeId?: number | null
  memberType?: string
}

export interface MemberUpdatePayload {
  phone: string
  balance?: number | null
  discount?: number | null
}

export interface PosPaymentItem {
  productId: number
  quantity: number
}

export interface PosMemberPaymentPayload {
  memberId: number
  items: PosPaymentItem[]
  payType: 'BALANCE' | 'CASH' | 'MIXED'
  balanceAmount: number
  cashAmount: number
}

export interface PosPaymentResult {
  subtotal: number
  discount: number
  payable: number
  balancePaid: number
  cashPaid: number
  cashChange: number
  memberBalance: number
  billNo: string
}

export interface PosCashPaymentPayload {
  items: PosPaymentItem[]
  cashAmount: number
}

export interface PosCashPaymentResult {
  subtotal: number
  payable: number
  cashPaid: number
  cashChange: number
  billNo: string
}

export interface StoreBillItem {
  productId: number
  sku: string | null
  productName: string
  unit: string | null
  unitPrice: number
  quantity: number
  amount: number
}

export interface StoreBill {
  id: number
  billNo: string
  storeId: number
  memberId: number | null
  customerName: string
  customerPhone: string | null
  payType: string
  subtotal: number
  discountAmount: number
  payable: number
  balancePaid: number
  cashPaid: number
  cashChange: number
  cashierName: string
  cashierNo: string
  createdAt: string
  items: StoreBillItem[]
}

export interface StockMovement {
  id: number
  storeId: number | null
  storeName: string | null
  productId: number
  sku: string | null
  productName: string
  unit: string | null
  type: string
  quantity: number
  balanceAfter: number
  referenceNo: string | null
  remark: string | null
  createdAt: string
}

export interface InventoryQuery {
  page: number
  size: number
  storeId?: number
  type?: string
  keyword?: string
  startDate?: string
  endDate?: string
}

export interface InventorySummary {
  productCount: number
  totalStock: number
  warningCount: number
  todayOutbound: number
}

export interface ReportSummary {
  todaySales: number
  todayOrders: number
  todayAvg: number
  weekSales: number
  weekOrders: number
  monthSales: number
  monthOrders: number
  rangeSales: number
  rangeOrders: number
  rangeProfit: number
}

export interface ReportTrendItem {
  date: string
  orderCount: number
  salesAmount: number
}

export interface ReportProductRankItem {
  productId: number
  sku: string | null
  productName: string
  quantity: number
  salesAmount: number
  costAmount: number
  profit: number
}

export interface ReportCashierItem {
  cashierName: string | null
  cashierNo: string | null
  orderCount: number
  salesAmount: number
  cashAmount: number
  balanceAmount: number
}

export interface ReportStoreItem {
  storeId: number
  storeName: string
  orderCount: number
  salesAmount: number
  profit: number
}

export interface ReportOverview {
  summary: ReportSummary
  trend: ReportTrendItem[]
  productRanking: ReportProductRankItem[]
  cashierRanking: ReportCashierItem[]
  storeRanking: ReportStoreItem[]
}

export interface PurchaseItem {
  productId: number
  sku: string | null
  productName: string
  unit: string | null
  purchasePrice: number
  quantity: number
  amount: number
}

export interface PurchaseOrder {
  id: number
  orderNo: string
  storeId: number
  storeName: string
  supplier: string
  totalAmount: number
  itemCount: number
  hasAttachment: boolean
  attachmentName: string | null
  remark: string | null
  createdByName: string | null
  createdByNo: string | null
  createdAt: string
  items: PurchaseItem[]
}

export interface SysUser {
  id: number
  name: string
  phone: string | null
  jobTitle: string | null
  username: string
  roleId: number
  roleCode: string
  roleName: string
  roleCategory: string
  storeId: number | null
  storeName: string | null
  status: number
  createdAt: string
}

export interface LoginResult {
  token: string
  user: SysUser
  mustChangePassword: boolean
}

export interface AuthMeResult {
  user: SysUser
  mustChangePassword: boolean
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export interface PublicChangePasswordPayload extends ChangePasswordPayload {
  username: string
}

export interface UserPayload {
  name: string
  phone?: string
  jobTitle?: string
  username: string
  password?: string
  roleId: number | null
  storeId: number | null
  status: number
}

export interface UserQuery {
  page: number
  size: number
  keyword?: string
  roleId?: number
  storeId?: number
}

export interface EmployeePayload {
  name: string
  phone?: string
  jobTitle?: string
  storeId: number | null
  status: number
}

export interface EmployeeCreatePayload {
  name: string
  phone?: string
  jobTitle?: string
  roleId: number
  storeId: number | null
  status: number
}

export interface EmployeeQuery {
  page: number
  size: number
  keyword?: string
  storeId?: number
}
