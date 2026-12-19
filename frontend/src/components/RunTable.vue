<template>
  <q-table
    flat
    bordered
    :rows="runs"
    :columns="columns"
    row-key="id"
    :pagination="{ rowsPerPage: 0 }"
    hide-pagination
    no-data-label="還沒有執行紀錄，到「排程任務」按「立即執行」試試看"
    class="run-table"
    @row-click="(_e: Event, row: Run) => emit('open', row.id)"
  >
    <template #body-cell-status="{ row }">
      <q-td><StatusChip :status="row.status" /></q-td>
    </template>
    <template #body-cell-result="{ row }">
      <q-td class="result">
        <span :class="row.status === 'FAILED' ? 'text-negative' : ''">{{ row.message ?? '執行中…' }}</span>
      </q-td>
    </template>
    <template #body-cell-action>
      <q-td><q-btn flat dense round icon="visibility" color="primary" aria-label="查看詳情" /></q-td>
    </template>
  </q-table>
</template>

<script setup lang="ts">
import type { QTableColumn } from 'quasar';
import type { Run } from '../api';
import { formatDateTime, formatDuration, triggerLabel } from '../format';
import StatusChip from './StatusChip.vue';

defineProps<{ runs: Run[] }>();
const emit = defineEmits<{ open: [id: number] }>();

const columns: QTableColumn<Run>[] = [
  { name: 'id', label: '#', field: 'id', align: 'left' },
  { name: 'status', label: '狀態', field: 'status', align: 'left' },
  { name: 'task', label: '任務', field: 'taskName', align: 'left' },
  { name: 'trigger', label: '觸發', field: (r) => triggerLabel[r.trigger], align: 'left' },
  { name: 'startedAt', label: '開始時間', field: (r) => formatDateTime(r.startedAt), align: 'left' },
  { name: 'duration', label: '耗時', field: (r) => formatDuration(r.durationMs), align: 'right' },
  { name: 'attempts', label: '嘗試', field: 'attempts', align: 'right' },
  { name: 'result', label: '結果', field: 'message', align: 'left' },
  { name: 'action', label: '', field: 'id' },
];
</script>

<style scoped>
.run-table :deep(tbody tr) {
  cursor: pointer;
}
.result {
  max-width: 360px;
  white-space: normal;
}
</style>
