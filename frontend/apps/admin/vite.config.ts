import path from 'node:path'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, __dirname, '')
  const apiPrefix = env.VITE_BASE_API || '/dev-api'
  const apiTarget = env.VITE_API_TARGET || 'http://localhost:8086'
  const apiPrefixPattern = new RegExp(`^${apiPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}`)

  return {
    base: env.VITE_APP_BASE || '/admin/',
    plugins: [vue()],
    resolve: {
      alias: {
        '@': path.resolve(__dirname, 'src'),
        '@shared': path.resolve(__dirname, '../../packages/shared/src')
      }
    },
    server: {
      host: '0.0.0.0',
      port: Number(env.VITE_PORT) || 8080,
      open: false,
      proxy: {
        [apiPrefix]: {
          target: apiTarget,
          changeOrigin: true,
          rewrite: path => path.replace(apiPrefixPattern, '')
        },
        '/profile': {
          target: apiTarget,
          changeOrigin: true
        },
        '/media': {
          target: apiTarget,
          changeOrigin: true
        },
        '/v3/api-docs': {
          target: apiTarget,
          changeOrigin: true
        }
      }
    },
    css: {
      preprocessorOptions: {
        scss: {
          additionalData: '@use "@shared/styles/blog-theme.scss" as *;'
        }
      }
    },
    build: {
      outDir: path.resolve(__dirname, '../../dist/admin'),
      emptyOutDir: true,
      sourcemap: false
    }
  }
})
