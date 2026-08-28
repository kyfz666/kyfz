import { defineStore } from 'pinia'
import { taskEventsUrl } from '../api/tasks'

interface TaskNode { node: string; status: string; error?: string }

export const useTaskStore = defineStore('tasks', {
  state: () => ({ nodes: [] as TaskNode[], taskId: '', source: null as EventSource | null }),
  actions: {
    subscribe(taskId: string) {
      this.disconnect(); this.taskId = taskId
      let reconnectAttempts = 0
      const connect = () => {
        const source = new EventSource(taskEventsUrl(taskId)); this.source = source
        const applyEvent = (event: MessageEvent<string>) => { reconnectAttempts = 0; const incoming = JSON.parse(event.data) as TaskNode; const index = this.nodes.findIndex((node) => node.node === incoming.node); if (index >= 0) this.nodes[index] = incoming; else this.nodes.push(incoming) }
        source.onmessage = applyEvent
        source.addEventListener('task', applyEvent)
        source.onerror = () => { source.close(); if (reconnectAttempts < 3) { reconnectAttempts += 1; connect() } else this.source = null }
      }
      connect()
    },
    disconnect() { this.source?.close(); this.source = null },
  },
})
