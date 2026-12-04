import http from './http'
import type {
  ApiResponse,
  AuthMeResult,
  ChangePasswordPayload,
  LoginResult,
  PublicChangePasswordPayload,
} from './types'

export async function login(username: string, password: string): Promise<LoginResult> {
  const response = await http.post<ApiResponse<LoginResult>>('/auth/login', { username, password })
  return response.data.data
}

export async function fetchMe(): Promise<AuthMeResult> {
  const response = await http.get<ApiResponse<AuthMeResult>>('/auth/me')
  return response.data.data
}

export async function changePassword(payload: ChangePasswordPayload): Promise<void> {
  await http.post<ApiResponse<void>>('/auth/change-password', payload)
}

export async function changePasswordByLogin(payload: PublicChangePasswordPayload): Promise<void> {
  await http.post<ApiResponse<void>>('/auth/change-password-public', payload)
}
