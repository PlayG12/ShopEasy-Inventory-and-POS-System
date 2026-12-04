import http from './http'
import type { ApiResponse, Member, MemberPayload, MemberUpdatePayload, PageResult } from './types'

export async function fetchMembers(query: {
  page: number
  size: number
  keyword?: string
  storeId?: number
}): Promise<PageResult<Member>> {
  const response = await http.get<ApiResponse<PageResult<Member>>>('/members', { params: query })
  return response.data.data
}

export async function createMember(payload: MemberPayload): Promise<number> {
  const response = await http.post<ApiResponse<number>>('/members', payload)
  return response.data.data
}

export async function updateMember(id: number, payload: MemberUpdatePayload): Promise<void> {
  await http.put<ApiResponse<void>>(`/members/${id}`, payload)
}

export async function deleteMember(id: number): Promise<void> {
  await http.delete<ApiResponse<void>>(`/members/${id}`)
}
