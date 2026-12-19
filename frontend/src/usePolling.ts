import { onBeforeUnmount, onMounted } from 'vue';

/** 進入頁面時立即執行一次，之後每隔幾秒重新整理，離開頁面時停止 */
export function usePolling(fn: () => Promise<void> | void, intervalMs = 3000) {
  let timer: number | undefined;
  onMounted(() => {
    void fn();
    timer = window.setInterval(() => void fn(), intervalMs);
  });
  onBeforeUnmount(() => window.clearInterval(timer));
}
