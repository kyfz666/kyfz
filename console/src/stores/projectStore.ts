import { defineStore } from 'pinia'
import { createProject, deleteProject, listProjects } from '../api/projects'
import type { Project } from '../api/types'

export const useProjectStore = defineStore('projects', {
  state: () => ({ projects: [] as Project[], loading: false, error: '' }),
  actions: {
    async fetch() { this.loading = true; this.error = ''; try { this.projects = await listProjects() } catch (error) { this.error = String(error) } finally { this.loading = false } },
    async create(name: string, requirement: string) { const project = await createProject(name, requirement); this.projects.unshift(project); return project },
    async remove(id: string) { await deleteProject(id); this.projects = this.projects.filter((project) => project.id !== id) },
  },
})
