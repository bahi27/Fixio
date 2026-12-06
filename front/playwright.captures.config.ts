import { defineConfig, devices } from '@playwright/test';

/** Captures d'écran du site construit (docs/captures). Le serveur doit tourner, comme pour npm run e2e. */
export default defineConfig({
  testDir: 'captures',
  workers: 1,
  reporter: 'list',
  use: { baseURL: 'http://localhost:5173', locale: 'fr-FR', timezoneId: 'Europe/Paris' },
  projects: [{ name: 'chromium', use: devices['Desktop Chrome'] }],
  webServer: { command: 'npm run build && npm run preview', url: 'http://localhost:5173' },
});
