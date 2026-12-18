import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import {frontendSecurity} from '../scripts/frontendSecurity';

export default defineConfig(({ mode }) => {
  const backendTarget = loadEnv(mode, '.', '').VITE_BACKEND_TARGET || 'http://127.0.0.1:8080';
  const proxy = {
    '/api': { target: backendTarget, changeOrigin: true },
    '/oauth2': { target: backendTarget, changeOrigin: true },
    '/login/oauth2': { target: backendTarget, changeOrigin: true },
    '/logout': { target: backendTarget, changeOrigin: true },
  };
  return {
    plugins: [frontendSecurity(),react()],
    build: {rollupOptions:{output:{manualChunks(id){if(id.includes('/i18n/'))return 'translations';}}}},
    server: {
      host: '127.0.0.1',
      port: 5174,
      strictPort: true,
      allowedHosts: ['client.zikmarket.com'],
      proxy,
    },
    preview: {
      host: '127.0.0.1',
      port: 5174,
      strictPort: true,
      allowedHosts: ['client.zikmarket.com'],
      proxy,
    },
  };
});
