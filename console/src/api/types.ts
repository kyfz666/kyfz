export interface ApiResponse<T> {
  success: boolean
  data: T | null
  error: { code: string; message: string } | null
}

export interface Project {
  id: string
  name: string
  requirement: string
  status: string
  currentVersionId: string | null
}

export interface Task {
  id: string
  projectId: string
  state: string
  retryCount: number
  errorMessage?: string | null
}

export interface Preview {
  id: string
  projectId: string
  versionId: string
  port: number
  status: string
  url: string
}
