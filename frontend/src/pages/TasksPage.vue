<template>
  <h1 class="page-title">排程任務</h1>
  <p class="page-desc">每個任務會依排程自動執行，也可以按「立即執行」馬上看機器人工作。</p>

  <div class="row q-col-gutter-md">
    <div v-for="task in tasks" :key="task.id" class="col-12 col-lg-6">
      <q-card flat bordered class="task-card">
        <q-card-section>
          <div class="row items-start no-wrap">
            <div class="col">
              <div class="text-subtitle1 text-weight-bold">{{ task.name }}</div>
              <q-badge outline color="primary" :label="task.robotLabel" />
            </div>
            <q-toggle
              :model-value="task.enabled"
              :label="task.enabled ? '啟用中' : '已停用'"
              left-label
              color="primary"
              @update:model-value="(v: boolean) => save(task, { enabled: v })"
            />
          </div>
          <p class="text-grey-8 q-mt-sm q-mb-md">{{ task.description }}</p>

          <div class="facts">
            <div><span>排程</span>{{ describeCron(task.cron) }} <span class="mono text-grey-6 q-ml-xs">{{ task.cron }}</span></div>
            <div><span>下次執行</span>{{ task.enabled ? formatDateTime(task.nextRunAt) : '—（已停用）' }}</div>
            <div><span>失敗重試</span>{{ task.maxRetries }} 次</div>
            <div><span>人工作業</span>約 {{ task.manualMinutesPerRun }} 分鐘／次</div>
            <div>
              <span>上次結果</span>
              <template v-if="task.lastRun">
                <StatusChip :status="task.lastRun.status" />
                <a href="#" class="q-ml-xs" @click.prevent="openRunId = task.lastRun.id">{{ task.lastRun.message ?? '查看' }}</a>
              </template>
              <template v-else>尚未執行</template>
            </div>
          </div>
        </q-card-section>
        <q-separator />
        <q-card-actions>
          <q-btn
            unelevated
            color="primary"
            icon="play_arrow"
            label="立即執行"
            :loading="task.running || starting === task.id"
            @click="runNow(task)"
          >
            <template #loading>
              <q-spinner-gears class="on-left" />執行中…
            </template>
          </q-btn>
          <q-btn flat color="primary" icon="edit_calendar" label="修改排程" @click="edit(task)" />
        </q-card-actions>
      </q-card>
    </div>
  </div>

  <q-dialog v-model="editing.open">
    <q-card style="width: 440px; max-width: 92vw">
      <q-card-section class="text-h6">修改排程：{{ editing.task?.name }}</q-card-section>
      <q-card-section class="q-gutter-md q-pt-none">
        <q-input v-model="editing.cron" label="Cron（秒 分 時 日 月 週）" class="mono" :hint="describeCron(editing.cron)" outlined />
        <div class="q-gutter-xs">
          <q-chip v-for="p in presets" :key="p" clickable outline color="primary" @click="editing.cron = p">{{ describeCron(p) }}</q-chip>
        </div>
        <q-input v-model.number="editing.maxRetries" type="number" min="0" max="5" label="失敗重試次數（0～5）" outlined />
      </q-card-section>
      <q-card-actions align="right">
        <q-btn flat label="取消" v-close-popup />
        <q-btn unelevated color="primary" label="儲存" @click="saveEdit" />
      </q-card-actions>
    </q-card>
  </q-dialog>

  <RunDetailDialog :run-id="openRunId" @close="openRunId = null" />
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useQuasar } from 'quasar';
import { api, type Task } from '../api';
import { describeCron, formatDateTime } from '../format';
import { usePolling } from '../usePolling';
import StatusChip from '../components/StatusChip.vue';
import RunDetailDialog from '../components/RunDetailDialog.vue';

const $q = useQuasar();
const tasks = ref<Task[]>([]);
const starting = ref<number | null>(null);
const openRunId = ref<number | null>(null);
const presets = ['0 0 8 * * MON-FRI', '0 0 * * * *', '0 */5 * * * *'];
const editing = reactive({ open: false, task: null as Task | null, cron: '', maxRetries: 0 });

async function load() {
  tasks.value = await api.tasks();
}
usePolling(load, 2000);

async function runNow(task: Task) {
  starting.value = task.id;
  try {
    const run = await api.runTask(task.id);
    $q.notify({ type: 'info', message: `已開始執行「${task.name}」`, actions: [{ label: '查看過程', color: 'white', handler: () => (openRunId.value = run.id) }] });
    openRunId.value = run.id;
    await load();
  } catch (e) {
    $q.notify({ type: 'negative', message: (e as Error).message });
  } finally {
    starting.value = null;
  }
}

async function save(task: Task, change: Partial<Pick<Task, 'cron' | 'enabled' | 'maxRetries'>>) {
  try {
    await api.updateTask(task.id, {
      cron: change.cron ?? task.cron,
      enabled: change.enabled ?? task.enabled,
      maxRetries: change.maxRetries ?? task.maxRetries,
    });
    $q.notify({ type: 'positive', message: '已更新排程，立即生效' });
    await load();
    return true;
  } catch (e) {
    $q.notify({ type: 'negative', message: (e as Error).message });
    return false;
  }
}

function edit(task: Task) {
  Object.assign(editing, { open: true, task, cron: task.cron, maxRetries: task.maxRetries });
}

async function saveEdit() {
  if (editing.task && (await save(editing.task, { cron: editing.cron, maxRetries: Number(editing.maxRetries) }))) {
    editing.open = false;
  }
}
</script>

<style scoped>
.task-card {
  border-radius: 10px;
  height: 100%;
}
.facts {
  display: grid;
  gap: 6px;
  font-size: 14px;
}
.facts > div {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}
.facts span:first-child {
  width: 72px;
  flex: none;
  color: #66655f;
}
</style>
