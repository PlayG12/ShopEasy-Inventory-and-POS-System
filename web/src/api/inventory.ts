import http from './http'
import type { ApiResponse, InventoryQuery, InventorySummary, PageResult, StockMovement } from './types'

export async function fetchStockMovements(query: InventoryQuery): Promise<PageResult<StockMovement>> {
  const response = await http.get<ApiResponse<PageResult<StockMovement>>>('/inventory/movements', { params: query })
  return response.data.data
}

export async function fetchInventorySummary(storeId?: number): Promise<InventorySummary> {
  const response = await http.get<ApiResponse<InventorySummary>>('/inventory/summary', {
    params: storeId === undefined ? {} : { storeId },
  })
  return response.data.data
}
