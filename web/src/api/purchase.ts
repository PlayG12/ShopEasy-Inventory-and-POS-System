import http from './http'
import type { ApiResponse, PageResult, PurchaseOrder } from './types'

export interface PurchaseQuery {
  page: number
  size: number
  storeId?: number
  keyword?: string
  startDate?: string
  endDate?: string
}

export async function fetchPurchases(query: PurchaseQuery): Promise<PageResult<PurchaseOrder>> {
  const response = await http.get<ApiResponse<PageResult<PurchaseOrder>>>('/purchases', { params: query })
  return response.data.data
}

export async function createPurchase(formData: FormData): Promise<number> {
  const response = await http.post<ApiResponse<number>>('/purchases', formData)
  return response.data.data
}

export async function downloadPurchaseAttachment(id: number): Promise<Blob> {
  const response = await http.get(`/purchases/${id}/attachment`, { responseType: 'blob' })
  return response.data as Blob
}
