import { createRouter, createWebHistory } from 'vue-router'
import ProjectListView from '../views/ProjectListView.vue'
import ProjectWorkspaceView from '../views/ProjectWorkspaceView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [{ path: '/', component: ProjectListView }, { path: '/projects/:projectId', component: ProjectWorkspaceView }],
})
