import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import {frontendSecurity} from '../scripts/frontendSecurity';

export default defineConfig(({ mode }) => {
  const backendTarget = loadEnv(mode, '.', '').VITE_BACKEND_TARGET || 'http://127.0.0.1:8080';
  const proxy = { '/api': { target: backendTarget, changeOrigin: true } };
  return {
    plugins: [frontendSecurity(),react()],
    server: {
      host: '127.0.0.1',
      port: 5173,
      strictPort: true,
      allowedHosts: ['admin.zikmarket.com'],
      proxy,
    },
    preview: {
      host: '127.0.0.1',
      port: 5173,
      strictPort: true,
      allowedHosts: ['admin.zikmarket.com'],
      proxy,
    },
    resolve: {
      alias: [{ find: /^~(.+)$/, replacement: '$1' }],
    },
  };
});
