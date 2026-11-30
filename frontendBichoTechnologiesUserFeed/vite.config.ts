import { svelte } from '@sveltejs/vite-plugin-svelte'
import { defineConfig } from 'vite'

const backend = process.env.BICHO_PROXY_TARGET ?? 'http://127.0.0.1:8080';
const proxy = { '/api': backend, '/oauth2': backend, '/login/oauth2': backend };
export default defineConfig({
  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [svelte()],
  server: { proxy },
  preview: { proxy },
})
