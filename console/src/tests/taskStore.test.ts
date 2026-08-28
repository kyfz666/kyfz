import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useTaskStore } from '../stores/taskStore'

class FakeEventSource {
  static instances: FakeEventSource[] = []
  onmessage: ((event: MessageEvent<string>) => void) | null = null
  onerror: (() => void) | null = null
  private readonly listeners = new Map<string, (event: MessageEvent<string>) => void>()
  close = vi.fn()
  constructor(readonly url: string) { FakeEventSource.instances.push(this) }
  emit(data: unknown) { this.onmessage?.({ data: JSON.stringify(data) } as MessageEvent<string>) }
  emitTask(data: unknown) { this.listeners.get('task')?.({ data: JSON.stringify(data) } as MessageEvent<string>) }
  addEventListener(type: string, listener: (event: MessageEvent<string>) => void) { this.listeners.set(type, listener) }
}

describe('taskStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    FakeEventSource.instances = []
    vi.stubGlobal('EventSource', FakeEventSource)
  })

  it('applies SSE node events in order', () => {
    const store = useTaskStore()
    store.subscribe('task-1')
    const source = FakeEventSource.instances[0]

    source.emit({ node: 'analysis', status: 'RUNNING' })
    source.emit({ node: 'analysis', status: 'SUCCEEDED' })

    expect(store.nodes).toEqual([{ node: 'analysis', status: 'SUCCEEDED' }])
  })

  it('applies named task events emitted by the backend', () => {
    const store = useTaskStore()
    store.subscribe('task-1')

    FakeEventSource.instances[0].emitTask({ node: 'code-generation', status: 'SUCCEEDED' })

    expect(store.nodes).toEqual([{ node: 'code-generation', status: 'SUCCEEDED' }])
  })

  it('reconnects after an SSE error', () => {
    const store = useTaskStore()
    store.subscribe('task-1')
    FakeEventSource.instances[0].onerror?.()

    expect(FakeEventSource.instances[0].close).toHaveBeenCalledOnce()
    expect(FakeEventSource.instances).toHaveLength(2)
  })
})
