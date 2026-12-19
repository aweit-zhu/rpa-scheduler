import { createRouter, createWebHashHistory } from 'vue-router';

export const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', component: () => import('./pages/DashboardPage.vue'), meta: { title: '總覽' } },
    { path: '/tasks', component: () => import('./pages/TasksPage.vue'), meta: { title: '排程任務' } },
    { path: '/runs', component: () => import('./pages/RunsPage.vue'), meta: { title: '執行紀錄' } },
    { path: '/orders', component: () => import('./pages/OrdersPage.vue'), meta: { title: '匯入的訂單' } },
  ],
});
