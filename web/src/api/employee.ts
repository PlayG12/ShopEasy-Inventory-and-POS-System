import http from './http'
import type {
  ApiResponse,
  EmployeeCreatePayload,
  EmployeePayload,
  EmployeeQuery,
  PageResult,
  SysUser,
} from './types'

export async function fetchEmployees(query: EmployeeQuery): Promise<PageResult<SysUser>> {
  const response = await http.get<ApiResponse<PageResult<SysUser>>>('/employees', { params: query })
  return response.data.data
}

export async function createEmployee(payload: EmployeeCreatePayload): Promise<SysUser> {
  const response = await http.post<ApiResponse<SysUser>>('/employees', payload)
  return response.data.data
}

export async function updateEmployee(id: number, payload: EmployeePayload): Promise<void> {
  await http.put<ApiResponse<void>>(`/employees/${id}`, payload)
}
