import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    // 開發時把 API 與模擬供應商網站轉給 Spring Boot
    proxy: {
      '/api': 'http://localhost:8080',
      '/supplier': 'http://localhost:8080',
    },
  },
  build: {
    // 打包結果放進 Spring Boot 的靜態資源，部署時只要一個 jar
    outDir: '../backend/src/main/resources/static',
    emptyOutDir: true,
  },
});
