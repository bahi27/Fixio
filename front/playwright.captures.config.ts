import { defineConfig, devices } from '@playwright/test';

/**
 * Captures d’écran du site construit, dans docs/captures (ignoré par Git). Le serveur doit tourner,
 * comme pour npm run e2e.
 * CAPTURES_SITE choisit une autre adresse que http://localhost:5173 (port déjà pris par `npm run dev`).
 */
const SITE = process.env.CAPTURES_SITE ?? 'http://localhost:5173';
const PORT = new URL(SITE).port;

export default defineConfig({
  testDir: 'captures',
  workers: 1,
  reporter: 'list',
  use: { baseURL: SITE, locale: 'fr-FR', timezoneId: 'Europe/Paris' },
  projects: [{ name: 'chromium', use: devices['Desktop Chrome'] }],
  webServer: {
    command: `npm run build && npx vite preview --port ${PORT} --strictPort`,
    url: SITE,
  },
});
