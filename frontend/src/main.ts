import { createApp, type Component } from 'vue';
import * as QuasarAll from 'quasar';
import { Quasar, Notify, Dialog, Ripple, ClosePopup } from 'quasar';
import quasarLang from 'quasar/lang/zh-TW';
import '@quasar/extras/material-icons/material-icons.css';
import 'quasar/dist/quasar.css';

import App from './App.vue';
import { router } from './router';
import './app.css';

// 不使用 Quasar 的 Vite 外掛，所以要自己註冊元件（QBtn、QTable…）
const components = Object.fromEntries(
  Object.entries(QuasarAll).filter(([name]) => /^Q[A-Z]/.test(name)),
) as Record<string, Component>;

createApp(App)
  .use(Quasar, {
    components,
    directives: { Ripple, ClosePopup },
    plugins: { Notify, Dialog },
    lang: quasarLang,
    config: {
      brand: { primary: '#2f6f5e', secondary: '#e0702b', positive: '#2e7d4f', negative: '#c0392b' },
    },
  })
  .use(router)
  .mount('#app');
