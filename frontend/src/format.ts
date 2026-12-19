const WEEKDAYS: Record<string, string> = {
  'MON-FRI': '週一至週五',
  '*': '每天',
  'SAT,SUN': '週末',
};

const pad = (n: string) => n.padStart(2, '0');

/** 把常見的 Spring cron 轉成中文說明，看不懂的就原樣顯示 */
export function describeCron(cron: string): string {
  const parts = cron.trim().split(/\s+/);
  if (parts.length !== 6) return cron;
  const [sec, min, hour, dom, mon, dow] = parts;
  if (sec !== '0' || dom !== '*' || mon !== '*') return cron;
  if (hour === '*' && min === '0' && dow === '*') return '每小時整點';
  if (hour === '*' && min.startsWith('*/') && dow === '*') return `每 ${min.slice(2)} 分鐘`;
  if (/^\d+$/.test(hour) && /^\d+$/.test(min) && WEEKDAYS[dow]) {
    return `${WEEKDAYS[dow]} ${pad(hour)}:${pad(min)}`;
  }
  return cron;
}

export function formatDateTime(iso: string | null): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleString('zh-TW', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  });
}

export function formatDuration(ms: number | null): string {
  if (ms == null) return '—';
  return ms < 1000 ? `${ms} ms` : `${(ms / 1000).toFixed(1)} 秒`;
}

export function formatMinutes(minutes: number): string {
  if (minutes < 60) return `${minutes} 分鐘`;
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return m === 0 ? `${h} 小時` : `${h} 小時 ${m} 分`;
}

export const statusMeta = {
  RUNNING: { label: '執行中', color: 'blue-7', icon: 'autorenew' },
  SUCCESS: { label: '成功', color: 'positive', icon: 'check_circle' },
  FAILED: { label: '失敗', color: 'negative', icon: 'error' },
} as const;

export const triggerLabel = { SCHEDULED: '排程', MANUAL: '手動' } as const;
