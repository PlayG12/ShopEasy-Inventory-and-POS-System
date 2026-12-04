import http from './http'
import type { ApiResponse, OperationLog, PageResult, Product, Store, StoreBill, SysUser } from './types'

export async function fetchStores(): Promise<Store[]> {
  const response = await http.get<ApiResponse<Store[]>>('/stores')
  return response.data.data
}

export async function fetchStore(id: number): Promise<Store> {
  const response = await http.get<ApiResponse<Store>>(`/stores/${id}`)
  return response.data.data
}

export async function fetchStoreEmployees(
  id: number,
  query: { page: number; size: number; keyword?: string },
): Promise<PageResult<SysUser>> {
  const response = await http.get<ApiResponse<PageResult<SysUser>>>(`/stores/${id}/employees`, { params: query })
  return response.data.data
}

export async function fetchStoreProducts(
  id: number,
  query: { page: number; size: number; keyword?: string; categoryId?: number },
): Promise<PageResult<Product>> {
  const response = await http.get<ApiResponse<PageResult<Product>>>(`/stores/${id}/products`, { params: query })
  return response.data.data
}

export async function fetchStoreBills(
  id: number,
  query: { page: number; size: number; keyword?: string },
): Promise<PageResult<StoreBill>> {
  const response = await http.get<ApiResponse<PageResult<StoreBill>>>(`/stores/${id}/bills`, { params: query })
  return response.data.data
}

export async function fetchStoreLogs(
  id: number,
  query: { page: number; size: number },
): Promise<PageResult<OperationLog>> {
  const response = await http.get<ApiResponse<PageResult<OperationLog>>>(`/stores/${id}/logs`, { params: query })
  return response.data.data
}

export async function deleteStoreLog(storeId: number, logId: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/stores/${storeId}/logs/${logId}`)
}
