export type RunStatus = 'RUNNING' | 'SUCCESS' | 'FAILED';
export type RunTrigger = 'SCHEDULED' | 'MANUAL';

export interface Run {
  id: number;
  taskId: number;
  taskName: string;
  trigger: RunTrigger;
  status: RunStatus;
  attempts: number;
  startedAt: string;
  finishedAt: string | null;
  durationMs: number | null;
  recordsProcessed: number | null;
  recordsImported: number | null;
  message: string | null;
  hasScreenshot: boolean;
}

export interface RunDetail {
  run: Run;
  log: string;
}

export interface Task {
  id: number;
  name: string;
  description: string;
  robotType: string;
  robotLabel: string;
  targetUrl: string;
  cron: string;
  enabled: boolean;
  maxRetries: number;
  manualMinutesPerRun: number;
  running: boolean;
  nextRunAt: string | null;
  lastRun: Run | null;
}

export interface Order {
  id: number;
  orderNo: string;
  orderDate: string;
  item: string;
  quantity: number;
  amount: number;
  dueDate: string;
  importedAt: string;
  runId: number;
}

export interface Dashboard {
  totalRuns: number;
  successRuns: number;
  failedRuns: number;
  successRate: number;
  runsToday: number;
  importedOrders: number;
  savedMinutes: number;
  activeTasks: number;
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const res = await fetch(url, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  });
  if (!res.ok) {
    let message = `${res.status} ${res.statusText}`;
    try {
      const body = await res.json();
      message = body.message || body.detail || message;
    } catch {
      // 回應不是 JSON 就用狀態碼
    }
    throw new Error(message);
  }
  return res.json() as Promise<T>;
}

export const api = {
  dashboard: () => request<Dashboard>('/api/dashboard'),
  tasks: () => request<Task[]>('/api/tasks'),
  runTask: (id: number) => request<Run>(`/api/tasks/${id}/run`, { method: 'POST' }),
  updateTask: (id: number, body: { cron: string; enabled: boolean; maxRetries: number }) =>
    request<Task>(`/api/tasks/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  runs: (limit = 50) => request<Run[]>(`/api/runs?limit=${limit}`),
  run: (id: number) => request<RunDetail>(`/api/runs/${id}`),
  orders: () => request<Order[]>('/api/orders'),
  screenshotUrl: (id: number, version: string) => `/api/runs/${id}/screenshot?v=${encodeURIComponent(version)}`,
};
