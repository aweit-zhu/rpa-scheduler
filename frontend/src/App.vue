<template>
  <q-layout view="hHh Lpr lff">
    <q-header class="bg-white text-dark" bordered>
      <q-toolbar>
        <q-btn flat round dense icon="menu" class="lt-md" @click="drawer = !drawer" aria-label="選單" />
        <q-avatar color="primary" text-color="white" size="34px" class="q-mr-sm" icon="smart_toy" />
        <q-toolbar-title class="text-weight-bold">
          RPA 排程管理平台
          <span class="text-caption text-grey-7 q-ml-sm gt-xs">讓機器人處理重複的工作</span>
        </q-toolbar-title>
        <q-btn flat dense no-caps icon="open_in_new" label="模擬供應商網站" href="/supplier/login" target="_blank" class="gt-xs" />
      </q-toolbar>
    </q-header>

    <q-drawer v-model="drawer" show-if-above bordered :width="220">
      <q-list padding>
        <q-item v-for="item in menu" :key="item.to" :to="item.to" exact clickable v-ripple active-class="menu-active">
          <q-item-section avatar><q-icon :name="item.icon" /></q-item-section>
          <q-item-section>{{ item.label }}</q-item-section>
        </q-item>
      </q-list>
    </q-drawer>

    <q-page-container>
      <q-page padding class="page">
        <router-view />
      </q-page>
    </q-page-container>
  </q-layout>
</template>

<script setup lang="ts">
import { ref } from 'vue';

const drawer = ref(false);
const menu = [
  { to: '/', label: '總覽', icon: 'dashboard' },
  { to: '/tasks', label: '排程任務', icon: 'event_repeat' },
  { to: '/runs', label: '執行紀錄', icon: 'history' },
  { to: '/orders', label: '匯入的訂單', icon: 'receipt_long' },
];
</script>

<style scoped>
.page {
  max-width: 1200px;
  margin: 0 auto;
}
.menu-active {
  color: var(--q-primary);
  background: #e3efea;
  font-weight: 700;
}
</style>
