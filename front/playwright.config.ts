import { defineConfig, devices } from '@playwright/test';

/**
 * Parcours joués dans un navigateur, sur le site construit (mêmes en-têtes de sécurité qu'en
 * production) et le vrai serveur. Le serveur doit déjà tourner : voir README, « Tester le site ».
 */
export default defineConfig({
  testDir: 'e2e',
  forbidOnly: Boolean(process.env.CI),
  workers: 1,
  timeout: 60_000,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: 'http://localhost:5173',
    locale: 'fr-FR',
    timezoneId: 'Europe/Paris',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: devices['Desktop Chrome'] }],
  webServer: {
    command: 'npm run build && npm run preview',
    url: 'http://localhost:5173',
  },
});
