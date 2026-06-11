import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import fs from 'fs'
import path from 'path'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const httpsKeyPath = env.VITE_HTTPS_KEY_PATH
  const httpsCertPath = env.VITE_HTTPS_CERT_PATH
  const https =
    httpsKeyPath && httpsCertPath
      ? {
          key: fs.readFileSync(path.resolve(process.cwd(), httpsKeyPath)),
          cert: fs.readFileSync(path.resolve(process.cwd(), httpsCertPath)),
        }
      : undefined

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      host: '0.0.0.0', // 允许局域网访问
      proxy: {
        '/api': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          rewrite: (proxyPath) => proxyPath.replace(/^\/api/, ''),
        },
      },
      https,
    },
  }
})
