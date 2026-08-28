import { request } from './http'
import type { Project } from './types'

export function listProjects() { return request<Project[]>('/api/projects') }
export function getProject(id: string) { return request<Project>(`/api/projects/${id}`) }
export function createProject(name: string, requirement: string) {
  return request<Project>('/api/projects', { method: 'POST', body: JSON.stringify({ name, requirement }) })
}
export function deleteProject(id: string) { return request<void>(`/api/projects/${id}`, { method: 'DELETE' }) }
