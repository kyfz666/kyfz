<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getProject } from '../api/projects'
import { startPreview } from '../api/previews'
import { createGenerationTask, ensureGenerationSucceeded, startGeneration } from '../api/tasks'
import { useTaskStore } from '../stores/taskStore'
import EditPanel from '../components/EditPanel.vue'
import FileTree from '../components/FileTree.vue'
import GenerationTimeline from '../components/GenerationTimeline.vue'
import PreviewFrame from '../components/PreviewFrame.vue'

const route = useRoute()
const project = ref<Awaited<ReturnType<typeof getProject>> | null>(null)
const taskStore = useTaskStore()
const selected = ref<unknown>(null)
const generating = ref(false)
const error = ref('')
const previewUrl = ref('')
const projectId = computed(() => String(route.params.projectId))
const previewOrigin = computed(() => previewUrl.value ? new URL(previewUrl.value).origin : '')

onMounted(async () => {
  project.value = await getProject(projectId.value)
})

async function generate() {
  if (generating.value) return

  generating.value = true
  error.value = ''

  try {
    const task = await createGenerationTask(projectId.value)
    taskStore.subscribe(task.id)
    ensureGenerationSucceeded(await startGeneration(projectId.value, task.id))
    project.value = await getProject(projectId.value)

    if (!project.value.currentVersionId) {
      throw new Error('生成完成后未找到可预览版本')
    }

    previewUrl.value = (await startPreview(projectId.value, project.value.currentVersionId)).url
  } catch (exception) {
    error.value = exception instanceof Error ? exception.message : String(exception)
  } finally {
    generating.value = false
  }
}
</script>

<template>
  <main class="min-h-screen bg-slate-950 p-4 text-slate-100">
    <header class="mb-4 flex items-center justify-between">
      <h1 class="text-xl">{{ project?.name ?? '项目工作区' }}</h1>
      <button
        class="rounded bg-indigo-500 px-3 py-2 disabled:cursor-not-allowed disabled:opacity-60"
        :disabled="generating"
        @click="generate"
      >
        {{ generating ? '生成中…' : '开始生成' }}
      </button>
    </header>

    <p v-if="error" class="mb-4 rounded border border-red-500/50 bg-red-950/50 p-3 text-sm text-red-200">
      {{ error }}
    </p>

    <div class="grid min-h-[80vh] grid-cols-[220px_1fr_320px] gap-4">
      <FileTree />
      <PreviewFrame
        :project-id="projectId"
        :version-id="project?.currentVersionId ?? ''"
        :preview-origin="previewOrigin"
        :preview-url="previewUrl"
        @element-selected="selected = $event"
      />
      <aside class="space-y-4">
        <GenerationTimeline :nodes="taskStore.nodes" />
        <EditPanel :context="selected" />
      </aside>
    </div>
  </main>
</template>
