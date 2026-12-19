import {fileURLToPath, URL} from 'node:url'
import {defineConfig} from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
    plugins: [vue()],
    resolve: {alias: {'@': fileURLToPath(new URL('./src', import.meta.url))}},
    server: {
        port: 5173,
        host: '0.0.0.0',
        // Keep the browser API URL same-origin while developing the SPA.
        // Vite forwards it to the Spring Cloud Gateway on port 8080.
        proxy: {
            '/api/': {
                target: 'http://127.0.0.1:8080',
                changeOrigin: true,
            },
        },
    },
    build: {target: 'es2022', sourcemap: true},
})
