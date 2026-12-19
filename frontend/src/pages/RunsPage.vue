<template>
  <h1 class="page-title">執行紀錄</h1>
  <p class="page-desc">每次執行都會留下逐步紀錄與截圖，點任一列查看機器人做了什麼。</p>
  <RunTable :runs="runs" @open="(id) => (openRunId = id)" />
  <RunDetailDialog :run-id="openRunId" @close="openRunId = null" />
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { api, type Run } from '../api';
import { usePolling } from '../usePolling';
import RunTable from '../components/RunTable.vue';
import RunDetailDialog from '../components/RunDetailDialog.vue';

const runs = ref<Run[]>([]);
const openRunId = ref<number | null>(null);

usePolling(async () => {
  runs.value = await api.runs(100);
});
</script>
