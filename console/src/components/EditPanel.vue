<script setup lang="ts">
defineProps<{ context: unknown }>()
</script>
<template><section class="rounded border border-slate-800 p-3"><h2 class="font-medium">AI 修改</h2><p class="mt-3 text-sm text-slate-400">{{ context ? '已选中元素，可提交修改。' : '点击预览中的元素开始修改。' }}</p><textarea class="mt-3 w-full rounded bg-slate-800 p-2" placeholder="修改要求" :disabled="!context" /></section></template>
