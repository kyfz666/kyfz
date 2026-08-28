import type { ApiResponse } from './types'

export async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...init })
  const envelope = await response.json() as ApiResponse<T>
  if (!response.ok || !envelope.success || envelope.data === null) {
    throw new Error(envelope.error?.message ?? `请求失败 (${response.status})`)
  }
  return envelope.data
}
