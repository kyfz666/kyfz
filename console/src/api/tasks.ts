import { request } from './http'
import type { Task } from './types'

export function createGenerationTask(projectId: string) {
  return request<Task>(`/api/projects/${projectId}/generation-tasks`, { method: 'POST' })
}
export function startGeneration(projectId: string, taskId: string) {
  return request<Task>(`/api/projects/${projectId}/generation-tasks/${taskId}/start`, { method: 'POST' })
}
export function ensureGenerationSucceeded(task: Task) {
  if (task.state !== 'SUCCEEDED') {
    throw new Error(task.errorMessage ?? '生成失败，请查看后端运行日志。')
  }
  return task
}
export function getTask(taskId: string) { return request<Task>(`/api/tasks/${taskId}`) }
export function cancelTask(taskId: string) { return request<Task>(`/api/tasks/${taskId}/cancel`, { method: 'POST' }) }
export function retryTask(taskId: string) { return request<Task>(`/api/tasks/${taskId}/retry`, { method: 'POST' }) }
export function taskEventsUrl(taskId: string) { return `/api/tasks/${taskId}/events` }
