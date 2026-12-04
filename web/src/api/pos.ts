import http from './http'
import type {
  ApiResponse,
  PosCashPaymentPayload,
  PosCashPaymentResult,
  PosMemberPaymentPayload,
  PosPaymentResult,
} from './types'

export async function submitMemberPayment(payload: PosMemberPaymentPayload): Promise<PosPaymentResult> {
  const response = await http.post<ApiResponse<PosPaymentResult>>('/pos/member-payment', payload)
  return response.data.data
}

export async function submitCashPayment(payload: PosCashPaymentPayload): Promise<PosCashPaymentResult> {
  const response = await http.post<ApiResponse<PosCashPaymentResult>>('/pos/cash-payment', payload)
  return response.data.data
}
