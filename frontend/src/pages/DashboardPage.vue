<template>
  <h1 class="page-title">總覽</h1>
  <p class="page-desc">機器人依排程自動處理重複的工作，這裡是目前的成果。</p>

  <div class="row q-col-gutter-md q-mb-lg">
    <div v-for="kpi in kpis" :key="kpi.label" class="col-6 col-md-3">
      <q-card flat bordered class="kpi" :class="{ highlight: kpi.highlight }">
        <q-card-section>
          <div class="row items-center no-wrap">
            <q-icon :name="kpi.icon" size="22px" class="q-mr-sm" />
            <span class="text-caption">{{ kpi.label }}</span>
          </div>
          <div class="kpi-value">{{ kpi.value }}</div>
          <div class="text-caption text-grey-7">{{ kpi.hint }}</div>
        </q-card-section>
      </q-card>
    </div>
  </div>

  <div class="row items-center q-mb-sm">
    <div class="text-subtitle1 text-weight-bold">最近的執行</div>
    <q-space />
    <q-btn flat dense no-caps color="primary" label="查看全部" icon-right="chevron_right" to="/runs" />
  </div>
  <RunTable :runs="runs" @open="(id) => (openRunId = id)" />
  <RunDetailDialog :run-id="openRunId" @close="openRunId = null" />
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { api, type Dashboard, type Run } from '../api';
import { formatMinutes } from '../format';
import { usePolling } from '../usePolling';
import RunTable from '../components/RunTable.vue';
import RunDetailDialog from '../components/RunDetailDialog.vue';

const data = ref<Dashboard | null>(null);
const runs = ref<Run[]>([]);
const openRunId = ref<number | null>(null);

usePolling(async () => {
  [data.value, runs.value] = await Promise.all([api.dashboard(), api.runs(8)]);
});

const kpis = computed(() => {
  const d = data.value;
  return [
    {
      label: '已省下的人工時間',
      value: d ? formatMinutes(d.savedMinutes) : '—',
      hint: '依每個任務的人工作業時間估算',
      icon: 'savings',
      highlight: true,
    },
    { label: '自動匯入的訂單', value: d ? `${d.importedOrders} 筆` : '—', hint: '不必再手動下載與登打', icon: 'receipt_long' },
    {
      label: '執行成功率',
      value: d ? (d.successRuns + d.failedRuns === 0 ? '—' : `${Math.round(d.successRate * 100)}%`) : '—',
      hint: d ? `成功 ${d.successRuns}・失敗 ${d.failedRuns}` : '',
      icon: 'verified',
    },
    { label: '今日執行', value: d ? `${d.runsToday} 次` : '—', hint: d ? `啟用中的任務 ${d.activeTasks} 個` : '', icon: 'today' },
  ];
});
</script>

<style scoped>
.kpi {
  height: 100%;
  border-radius: 10px;
}
.kpi.highlight {
  background: #2f6f5e;
  color: #fff;
}
.kpi.highlight .text-grey-7 {
  color: rgba(255, 255, 255, 0.75) !important;
}
.kpi-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.3;
  margin-top: 6px;
}
</style>
