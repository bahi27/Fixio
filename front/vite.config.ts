import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

// Le navigateur ne voit qu'une origine : /api est transmis au serveur, comme le proxy en production.
const proxy = { '/api': { target: process.env.FIXIO_API ?? 'http://localhost:8080' } };

// Mêmes en-têtes que le reverse proxy de production (docs/mise-en-production.md) : les tests de bout
// en bout échouent si une page a besoin de plus.
const entetes = {
  'Content-Security-Policy':
    "default-src 'self'; base-uri 'self'; form-action 'self'; object-src 'none'; frame-ancestors 'none'",
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'same-origin',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=(), payment=(), usb=()',
};

export default defineConfig({
  plugins: [react()],
  // La CSP interdit les adresses data: ; tout reste dans des fichiers.
  build: { assetsInlineLimit: 0 },
  server: { port: 5173, strictPort: true, proxy },
  preview: { port: 5173, strictPort: true, proxy, headers: entetes },
  test: { environment: 'jsdom', include: ['src/**/*.test.{ts,tsx}'], restoreMocks: true },
});
