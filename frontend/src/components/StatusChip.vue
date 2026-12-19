<template>
  <q-chip dense square :color="meta.color" text-color="white" :icon="meta.icon" :class="{ spinning: status === 'RUNNING' }">
    {{ meta.label }}
  </q-chip>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { RunStatus } from '../api';
import { statusMeta } from '../format';

const props = defineProps<{ status: RunStatus }>();
const meta = computed(() => statusMeta[props.status]);
</script>

<style scoped>
.spinning :deep(.q-icon) {
  animation: spin 1.2s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
