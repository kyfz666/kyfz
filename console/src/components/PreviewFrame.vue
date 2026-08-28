<script setup lang="ts">
import { isTrustedElementMessage } from '../lib/previewMessage'

const props = defineProps<{
  projectId: string
  versionId: string
  previewOrigin: string
  previewUrl: string
}>()
const emit = defineEmits<{ 'element-selected': [unknown] }>()

function receive(event: MessageEvent) {
  if (isTrustedElementMessage(event.data, event.origin, props.previewOrigin, props.projectId, props.versionId)) {
    emit('element-selected', event.data)
  }
}

window.addEventListener('message', receive)
</script>

<template>
  <section class="overflow-hidden rounded border border-slate-800 bg-white">
    <div class="border-b bg-slate-100 px-3 py-2 text-xs text-slate-500">Preview</div>
    <iframe
      v-if="previewUrl"
      :src="previewUrl"
      title="项目预览"
      class="h-[calc(80vh-40px)] w-full"
    />
    <p v-else class="flex h-[calc(80vh-40px)] items-center justify-center text-sm text-slate-500">
      生成完成后将在这里显示预览。
    </p>
  </section>
</template>
