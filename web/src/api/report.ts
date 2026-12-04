import http from './http'
import type { ApiResponse, ReportOverview } from './types'

export interface ReportQuery {
  storeId?: number
  startDate?: string
  endDate?: string
}

export async function fetchReportOverview(query: ReportQuery): Promise<ReportOverview> {
  const response = await http.get<ApiResponse<ReportOverview>>('/reports/overview', { params: query })
  return response.data.data
}
