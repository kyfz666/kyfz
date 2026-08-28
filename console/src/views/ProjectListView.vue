<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useProjectStore } from '../stores/projectStore'

const store = useProjectStore(); const router = useRouter(); const name = ref(''); const requirement = ref('')
onMounted(() => store.fetch())
async function create() { if (!name.value.trim()) return; const project = await store.create(name.value, requirement.value); router.push(`/projects/${project.id}`) }
</script>
<template>
  <main class="min-h-screen bg-slate-950 p-8 text-slate-100"><div class="mx-auto max-w-5xl">
    <h1 class="text-2xl font-semibold">AI Project Generator</h1><p class="mt-2 text-slate-400">本地项目</p>
    <form class="mt-8 flex gap-3" @submit.prevent="create"><input v-model="name" class="rounded bg-slate-800 px-3 py-2" placeholder="项目名称" /><input v-model="requirement" class="flex-1 rounded bg-slate-800 px-3 py-2" placeholder="自然语言需求" /><button class="rounded bg-indigo-500 px-4 py-2">新建</button></form>
    <p v-if="store.loading" class="mt-8 text-slate-400">加载中…</p><p v-else-if="store.error" class="mt-8 text-red-300">{{ store.error }}</p>
    <ul class="mt-8 grid gap-3 sm:grid-cols-2"><li v-for="project in store.projects" :key="project.id" class="rounded border border-slate-800 p-4"><button class="text-left" @click="router.push(`/projects/${project.id}`)"><strong>{{ project.name }}</strong><span class="mt-1 block text-sm text-slate-400">{{ project.status }}</span></button></li></ul>
  </div></main>
</template>
