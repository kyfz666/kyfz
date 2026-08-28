import { afterEach, describe, expect, it, vi } from 'vitest'
import { ensureGenerationSucceeded, startGeneration } from '../api/tasks'

describe('generation API', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('starts the newly created generation task', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({
      success: true,
      data: { id: 'task-1', projectId: 'project-1', state: 'SUCCEEDED', retryCount: 0 },
      error: null,
    })))
    vi.stubGlobal('fetch', fetchMock)

    await startGeneration('project-1', 'task-1')

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/projects/project-1/generation-tasks/task-1/start',
      expect.objectContaining({ method: 'POST' }),
    )
  })

  it('surfaces the backend generation failure reason', () => {
    expect(() => ensureGenerationSucceeded({
      id: 'task-1', projectId: 'project-1', state: 'FAILED', retryCount: 0,
      errorMessage: 'Model API Key is not configured',
    })).toThrow('Model API Key is not configured')
  })
})
