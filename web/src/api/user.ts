import http from './http'
import type { ApiResponse, PageResult, Role, SysUser, UserPayload, UserQuery } from './types'

export async function fetchRoles(): Promise<Role[]> {
  const response = await http.get<ApiResponse<Role[]>>('/roles')
  return response.data.data
}

export async function fetchUsers(query: UserQuery): Promise<PageResult<SysUser>> {
  const response = await http.get<ApiResponse<PageResult<SysUser>>>('/users', { params: query })
  return response.data.data
}

export async function createUser(payload: UserPayload): Promise<number> {
  const response = await http.post<ApiResponse<number>>('/users', payload)
  return response.data.data
}

export async function updateUser(id: number, payload: UserPayload): Promise<void> {
  await http.put<ApiResponse<void>>(`/users/${id}`, payload)
}

export async function deleteUser(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/users/${id}`)
}
