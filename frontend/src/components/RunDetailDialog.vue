<template>
  <q-dialog :model-value="runId != null" @update:model-value="(v) => !v && emit('close')" maximized-on-mobile>
    <q-card style="width: 960px; max-width: 95vw">
      <q-card-section class="row items-center q-pb-sm">
        <div class="text-h6">執行紀錄 #{{ runId }}</div>
        <q-space />
        <q-btn flat round dense icon="close" v-close-popup aria-label="關閉" />
      </q-card-section>

      <q-card-section v-if="detail" class="q-pt-none">
        <div class="row items-center q-gutter-sm q-mb-md">
          <StatusChip :status="detail.run.status" />
          <span class="text-weight-bold">{{ detail.run.taskName }}</span>
          <span class="text-grey-7">
            {{ triggerLabel[detail.run.trigger] }}・開始 {{ formatDateTime(detail.run.startedAt) }}・耗時
            {{ formatDuration(detail.run.durationMs) }}・嘗試 {{ detail.run.attempts }} 次
          </span>
        </div>
        <q-banner v-if="detail.run.message" dense rounded :class="detail.run.status === 'FAILED' ? 'bg-red-1 text-negative' : 'bg-green-1 text-positive'" class="q-mb-md">
          {{ detail.run.message }}
        </q-banner>

        <div class="row q-col-gutter-md">
          <div class="col-12 col-md-5">
            <div class="text-subtitle2 q-mb-xs">逐步紀錄</div>
            <pre class="log mono">{{ detail.log || '（尚無紀錄）' }}</pre>
          </div>
          <div class="col-12 col-md-7">
            <div class="text-subtitle2 q-mb-xs">{{ detail.run.status === 'FAILED' ? '失敗當下的畫面' : '機器人最後看到的畫面' }}</div>
            <a v-if="detail.run.hasScreenshot" :href="screenshot" target="_blank">
              <img :src="screenshot" alt="機器人執行畫面截圖" class="shot" />
            </a>
            <div v-else class="shot empty text-grey-6">{{ detail.run.status === 'RUNNING' ? '執行中，完成後會顯示截圖' : '沒有截圖' }}</div>
          </div>
        </div>
      </q-card-section>
      <q-inner-loading :showing="!detail" />
    </q-card>
  </q-dialog>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { api, type RunDetail } from '../api';
import { formatDateTime, formatDuration, triggerLabel } from '../format';
import StatusChip from './StatusChip.vue';

const props = defineProps<{ runId: number | null }>();
const emit = defineEmits<{ close: [] }>();

const detail = ref<RunDetail | null>(null);
let timer: number | undefined;

const screenshot = computed(() =>
  detail.value ? api.screenshotUrl(detail.value.run.id, `${detail.value.run.status}-${detail.value.run.attempts}`) : '',
);

async function load() {
  if (props.runId == null) return;
  detail.value = await api.run(props.runId);
  // 執行中就持續更新，讓使用者看到機器人一步一步做事
  window.clearTimeout(timer);
  if (detail.value.run.status === 'RUNNING') timer = window.setTimeout(load, 1500);
}

watch(
  () => props.runId,
  (id) => {
    window.clearTimeout(timer);
    detail.value = null;
    if (id != null) void load();
  },
  { immediate: true },
);
onBeforeUnmount(() => window.clearTimeout(timer));
</script>

<style scoped>
.log {
  background: #1e2422;
  color: #d7e3de;
  border-radius: 6px;
  padding: 12px;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 420px;
  overflow: auto;
  margin: 0;
}
.shot {
  width: 100%;
  border: 1px solid #ddd;
  border-radius: 6px;
  display: block;
}
.shot.empty {
  height: 240px;
  display: grid;
  place-items: center;
  background: #f5f5f3;
}
</style>
