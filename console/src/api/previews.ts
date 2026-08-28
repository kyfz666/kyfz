import { request } from './http'
import type { Preview } from './types'

export function startPreview(projectId: string, versionId: string) {
  return request<Preview>(`/api/projects/${projectId}/previews?versionId=${encodeURIComponent(versionId)}`, { method: 'POST' })
}
export function stopPreview(projectId: string, previewId: string) {
  return request<void>(`/api/projects/${projectId}/previews/${previewId}`, { method: 'DELETE' })
}
export function previewStatus(projectId: string, previewId: string) {
  return request<Preview>(`/api/projects/${projectId}/previews/${previewId}/status`)
}
