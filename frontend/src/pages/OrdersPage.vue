<template>
  <h1 class="page-title">匯入的訂單</h1>
  <p class="page-desc">機器人從供應商網站下載並匯入的訂單。同一張訂單只會匯入一次，重複執行也不會重複。</p>
  <q-table
    flat
    bordered
    :rows="orders"
    :columns="columns"
    row-key="id"
    :pagination="{ rowsPerPage: 20 }"
    no-data-label="還沒有訂單，到「排程任務」執行「每日供應商訂單匯入」"
  />
</template>

<script setup lang="ts">
import { ref } from 'vue';
import type { QTableColumn } from 'quasar';
import { api, type Order } from '../api';
import { formatDateTime } from '../format';
import { usePolling } from '../usePolling';

const orders = ref<Order[]>([]);
usePolling(async () => {
  orders.value = await api.orders();
}, 5000);

const columns: QTableColumn<Order>[] = [
  { name: 'orderNo', label: '訂單編號', field: 'orderNo', align: 'left', sortable: true },
  { name: 'orderDate', label: '訂單日期', field: 'orderDate', align: 'left', sortable: true },
  { name: 'item', label: '品項', field: 'item', align: 'left' },
  { name: 'quantity', label: '數量', field: 'quantity', align: 'right', sortable: true },
  {
    name: 'amount',
    label: '金額',
    field: 'amount',
    align: 'right',
    sortable: true,
    format: (v: number) => v.toLocaleString('zh-TW'),
  },
  { name: 'dueDate', label: '交期', field: 'dueDate', align: 'left', sortable: true },
  { name: 'importedAt', label: '匯入時間', field: (r) => formatDateTime(r.importedAt), align: 'left' },
  { name: 'runId', label: '執行 #', field: 'runId', align: 'right' },
];
</script>
