import http from './http'
import type { ApiResponse, LoginResult, SysUser } from './types'

export async function login(username: string, password: string): Promise<LoginResult> {
  const response = await http.post<ApiResponse<LoginResult>>('/auth/login', { username, password })
  return response.data.data
}

export async function fetchMe(): Promise<SysUser> {
  const response = await http.get<ApiResponse<SysUser>>('/auth/me')
  return response.data.data
}
