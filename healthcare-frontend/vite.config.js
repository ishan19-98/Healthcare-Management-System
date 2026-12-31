import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_');

  // The gateway sends no CORS headers, so the browser calls /api on this server
  // and Vite forwards the request to the gateway.
  const proxy = {
    '/api': {
      target: env.VITE_GATEWAY_URL || 'http://127.0.0.1:8080',
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/api/, ''),
      configure: (server) => {
        server.on('error', (_err, _req, res) => {
          if (!res.writeHead || res.headersSent) return;
          res.writeHead(502, { 'Content-Type': 'application/json' });
          res.end('{}');
        });
      },
    },
  };

  return { plugins: [react()], server: { port: 5173, proxy }, preview: { port: 4173, proxy } };
});
