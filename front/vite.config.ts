import react from '@vitejs/plugin-react';
import type { Plugin } from 'vite';
import { defineConfig } from 'vitest/config';
import { COULEUR_THEME, NOM_APPLICATION } from './src/config.ts';

// Le navigateur ne voit qu'une origine : /api est transmis au serveur, comme le proxy en production.
const proxy = { '/api': { target: process.env.BAHI27_API ?? 'http://localhost:8080' } };

// Mêmes en-têtes que le reverse proxy de production (docs/mise-en-production.md) : les tests de bout
// en bout échouent si une page a besoin de plus.
const entetes = {
  'Content-Security-Policy':
    "default-src 'self'; base-uri 'self'; form-action 'self'; object-src 'none'; frame-ancestors 'none'",
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'same-origin',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=(), payment=(), usb=()',
};

const icone = (taille: number) => ({
  src: `/icon-${taille}.png`,
  sizes: `${taille}x${taille}`,
  type: 'image/png',
});

const manifeste = JSON.stringify({
  name: NOM_APPLICATION,
  short_name: NOM_APPLICATION,
  lang: 'fr',
  start_url: '/',
  display: 'browser',
  theme_color: COULEUR_THEME,
  background_color: COULEUR_THEME,
  icons: [icone(192), icone(512)],
});

/** index.html et manifest.json prennent le nom et la couleur dans src/config.ts. */
const identite: Plugin = {
  name: 'identite',
  transformIndexHtml: (page) =>
    page
      .replaceAll('%NOM_APPLICATION%', NOM_APPLICATION)
      .replaceAll('%COULEUR_THEME%', COULEUR_THEME),
  configureServer: ({ middlewares }) => {
    middlewares.use('/manifest.json', (_requete, reponse) => reponse.end(manifeste));
  },
  generateBundle() {
    this.emitFile({ type: 'asset', fileName: 'manifest.json', source: manifeste });
  },
};

export default defineConfig({
  plugins: [react(), identite],
  // La CSP interdit les adresses data: ; tout reste dans des fichiers.
  build: { assetsInlineLimit: 0 },
  server: { port: 5173, strictPort: true, proxy },
  preview: { port: 5173, strictPort: true, proxy, headers: entetes },
  test: { environment: 'jsdom', include: ['src/**/*.test.{ts,tsx}'], restoreMocks: true },
});
