<script setup lang="ts">
defineProps<{ nodes: { node: string; status: string }[] }>()
</script>
<template><section class="rounded border border-slate-800 p-3"><h2 class="font-medium">生成进度</h2><ol class="mt-3 space-y-2 text-sm"><li v-for="item in nodes" :key="item.node" class="flex justify-between"><span>{{ item.node }}</span><span class="text-slate-400">{{ item.status }}</span></li></ol></section></template>
