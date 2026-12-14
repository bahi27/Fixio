import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import { COMPTES, MOT_DE_PASSE, preparer } from './donnees';
import type { Etat } from './donnees';

/**
 * Captures d'écran pour comparer deux versions du site : `CAPTURES=avant npm run captures`.
 * Les pages sont ouvertes par leur adresse, sans dépendre d'aucun libellé.
 */
const DOSSIER = `../docs/captures/${process.env.CAPTURES ?? 'apres'}`;
/** Adresse du site construit : 5173 par défaut, une autre si ce port est déjà pris. */
const SITE = process.env.CAPTURES_SITE ?? 'http://localhost:5173';
const ORDINATEUR = { width: 1280, height: 860 };
const TELEPHONE = { width: 390, height: 844 };

let etat: Etat;

test.beforeAll(async ({ playwright, browser }) => {
  const email = process.env.BAHI27_ADMIN_EMAIL ?? '';
  const motDePasse = process.env.BAHI27_ADMIN_MOT_DE_PASSE ?? '';
  const api = await playwright.request.newContext({ baseURL: SITE });
  etat = await preparer(api, browser, [email, motDePasse]);
  await api.dispose();
});

let visiteur = 10;

async function ouvrir(page: Page, email: string | null) {
  if (!email) return;
  const reponse = await page.request.post('/api/auth/connexion', {
    data: {
      email,
      motDePasse: email.startsWith('capture')
        ? MOT_DE_PASSE
        : process.env.BAHI27_ADMIN_MOT_DE_PASSE,
    },
    headers: {
      'X-Fixio-Client': 'web',
      Origin: SITE,
      'X-Forwarded-For': `198.19.1.${(visiteur += 1)}`,
    },
  });
  expect(reponse.ok()).toBe(true);
}

async function capturer(page: Page, nom: string, chemin: string, telephone = false) {
  await page.setViewportSize(telephone ? TELEPHONE : ORDINATEUR);
  await page.goto(chemin);
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  await expect(page.locator('[role="status"]:has-text("Chargement")')).toHaveCount(0);
  // Les photos se chargent à l'approche de l'écran : on parcourt la page avant de la photographier.
  await page.evaluate(async () => {
    for (let y = 0; y < document.body.scrollHeight; y += 400) {
      window.scrollTo(0, y);
      await new Promise((suite) => setTimeout(suite, 50));
    }
    window.scrollTo(0, 0);
  });
  await page.waitForLoadState('networkidle');
  await page.evaluate(() =>
    Promise.all([...document.images].map((image) => image.decode().catch(() => undefined))),
  );
  await page.screenshot({
    path: `${DOSSIER}/${nom}${telephone ? '-mobile' : ''}.png`,
    fullPage: true,
    animations: 'disabled',
  });
}

const ecrans = (e: Etat): [string, string | null, string, boolean?][] => [
  ['01-accueil', null, '/'],
  ['01-accueil', null, '/', true],
  ['02-connexion', null, '/connexion'],
  ['03-inscription', null, '/inscription'],
  ['04-accueil-client', COMPTES.client, '/'],
  ['05-mes-demandes', COMPTES.client, '/demandes'],
  ['05-mes-demandes', COMPTES.client, '/demandes', true],
  ['06-nouvelle-demande', COMPTES.client, '/demandes/nouvelle'],
  ['07-demande-et-offres', COMPTES.client, `/demandes/${e.demandeAvecOffres}`],
  ['07-demande-et-offres', COMPTES.client, `/demandes/${e.demandeAvecOffres}`, true],
  ['08-demande-brouillon', COMPTES.client, `/demandes/${e.demandeBrouillon}`],
  ['09-missions-client', COMPTES.client, '/missions'],
  ['10-mission-client', COMPTES.client, `/missions/${e.mission}`],
  ['11-demandes-disponibles', COMPTES.artisan, '/artisan/demandes'],
  ['12-demande-artisan', COMPTES.artisan, `/artisan/demandes/${e.demandeDisponible}`],
  ['13-mes-offres', COMPTES.artisan, '/artisan/offres'],
  ['14-mission-artisan', COMPTES.artisan, `/artisan/missions/${e.mission}`],
  ['15-profil-artisan', COMPTES.artisan, '/artisan/profil'],
  ['16-artisans-a-verifier', process.env.BAHI27_ADMIN_EMAIL ?? '', '/admin/artisans'],
  ['17-mon-compte', COMPTES.client, '/compte'],
  ['17-mon-compte', COMPTES.client, '/compte', true],
  ['18-mot-de-passe-oublie', null, '/mot-de-passe-oublie'],
  ['19-mentions-legales', null, '/mentions-legales'],
];

test('captures de chaque écran', async ({ browser }) => {
  test.setTimeout(400_000);
  // ECRANS=05 ne photographie que les écrans dont le nom contient ce motif.
  const choisis = ecrans(etat).filter(([nom]) => nom.match(process.env.ECRANS ?? ''));
  for (const [nom, compte, chemin, telephone] of choisis) {
    // Chaque capture vient d'une adresse différente : le serveur limite le débit par adresse.
    const contexte = await browser.newContext({
      locale: 'fr-FR',
      timezoneId: 'Europe/Paris',
      extraHTTPHeaders: { 'X-Forwarded-For': `198.19.2.${(visiteur += 1)}` },
    });
    const page = await contexte.newPage();
    await ouvrir(page, compte);
    await capturer(page, nom, chemin, telephone);
    await contexte.close();
    // Le serveur accepte 120 requêtes par minute et par compte : on laisse passer le temps.
    if (compte) await new Promise((suite) => setTimeout(suite, 8_000));
  }
});
