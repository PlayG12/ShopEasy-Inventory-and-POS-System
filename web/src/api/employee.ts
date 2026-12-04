import http from './http'
import type { ApiResponse, EmployeePayload, EmployeeQuery, PageResult, SysUser } from './types'

export async function fetchEmployees(query: EmployeeQuery): Promise<PageResult<SysUser>> {
  const response = await http.get<ApiResponse<PageResult<SysUser>>>('/employees', { params: query })
  return response.data.data
}

export async function updateEmployee(id: number, payload: EmployeePayload): Promise<void> {
  await http.put<ApiResponse<void>>(`/employees/${id}`, payload)
}
