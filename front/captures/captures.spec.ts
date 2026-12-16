import { writeFileSync } from 'node:fs';
import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import { COMPTES, MOT_DE_PASSE, preparer } from './donnees';
import type { Etat } from './donnees';

/**
 * Captures d'écran pour comparer deux versions du site : `CAPTURES=avant npm run captures`.
 * Les pages sont ouvertes par leur adresse, sans dépendre d'aucun libellé.
 */
const DOSSIER =
  process.env.CAPTURES_DOSSIER ?? `../docs/captures/${process.env.CAPTURES ?? 'apres'}`;
/** Adresse du site construit : 5173 par défaut, une autre si ce port est déjà pris. */
const SITE = process.env.CAPTURES_SITE ?? 'http://localhost:5173';
/** Téléphone, tablette, ordinateur. */
const LARGEURS = [390, 768, 1280];
const ADMIN = process.env.BAHI27_ADMIN_EMAIL ?? '';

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
      'X-Bahi27-Client': 'web',
      Origin: SITE,
      'X-Forwarded-For': `198.19.1.${(visiteur += 1)}`,
    },
  });
  expect(reponse.ok()).toBe(true);
}

/** Les photos se chargent à l'approche de l'écran : on parcourt la page avant de la photographier. */
async function chargerTout(page: Page) {
  await page.evaluate(async () => {
    for (let y = 0; y < document.body.scrollHeight; y += 400) {
      window.scrollTo(0, y);
      await new Promise((suite) => setTimeout(suite, 50));
    }
    window.scrollTo(0, 0);
  });
  await page.waitForLoadState('networkidle');
  // Une photo cachée n'est jamais chargée : l'attendre bloquerait tout.
  await page.evaluate(() =>
    Promise.all(
      [...document.images]
        .filter((image) => image.offsetParent)
        .map((image) => image.decode().catch(() => undefined)),
    ),
  );
}

/** Défauts mesurables : débordement, commandes de moins de 44 px, titres et boutons principaux. */
async function relever(page: Page, ecran: string) {
  return page.evaluate((nom) => {
    const visibles = (selecteur: string) =>
      [...document.querySelectorAll<HTMLElement>(selecteur)].filter((e) => e.offsetParent);
    const commandes = 'button, .bouton, .lien-menu, select, textarea, input:not([type=radio])';
    return {
      ecran: `${nom}-${window.innerWidth}`,
      debordement: document.documentElement.scrollWidth - window.innerWidth,
      titres: visibles('h1').length,
      boutonsPrincipaux: visibles('main .bouton-principal').map((e) => e.innerText.trim()),
      petits: visibles(commandes)
        .filter(
          (e) => e.getBoundingClientRect().height < 43.5 && e.getBoundingClientRect().width > 2,
        )
        .map((e) => `${e.innerText.trim() || e.id} (${Math.round(e.offsetHeight)} px)`),
    };
  }, ecran);
}

async function capturer(page: Page, nom: string, chemin: string) {
  await page.setViewportSize({ width: 1280, height: 860 });
  await page.goto(chemin);
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  await expect(page.locator('[role="status"]:has-text("Chargement")')).toHaveCount(0);
  const releves = [];
  for (const width of LARGEURS) {
    await page.setViewportSize({ width, height: 860 });
    await chargerTout(page);
    releves.push(await relever(page, nom));
    const path = `${DOSSIER}/${nom}-${width}.png`;
    await page.screenshot({ path, fullPage: true, animations: 'disabled' });
  }
  return releves;
}

const ecransPublics: [string, string | null, string][] = [
  ['01-accueil', null, '/'],
  ['02-recherche', null, '/recherche?q=plomb'],
  ['03-recherche-vide', null, '/recherche?q=zzz'],
  ['04-connexion', null, '/connexion'],
  ['05-inscription', null, '/inscription'],
  ['06-mot-de-passe-oublie', null, '/mot-de-passe-oublie'],
  ['07-reinitialisation', null, '/reinitialisation#jeton=UnJetonQuiNExistePas'],
  ['08-confirmation-email', null, '/confirmation-email#jeton=UnJetonQuiNExistePas'],
  ['09-mentions-legales', null, '/mentions-legales'],
  ['10-page-introuvable', null, '/inconnue'],
  ['11-securite', null, '/securite'],
  ['12-contact', null, '/contact'],
];

const ecransClient = (e: Etat): [string, string, string][] => [
  ['20-accueil-client', COMPTES.client, '/'],
  ['21-mes-demandes', COMPTES.client, '/demandes'],
  ['22-nouvelle-demande', COMPTES.client, '/demandes/nouvelle'],
  ['23-demande-et-offres', COMPTES.client, `/demandes/${e.demandeAvecOffres}`],
  ['23b-offre-recue', COMPTES.client, `/demandes/${e.demandeAvecOffres}/offres/${e.offreRecue}`],
  ['24-demande-brouillon', COMPTES.client, `/demandes/${e.demandeBrouillon}`],
  ['25-missions-client', COMPTES.client, '/missions'],
  ['26-mission-client', COMPTES.client, `/missions/${e.mission}`],
  ['29-mission-terminee-client', COMPTES.client, `/missions/${e.missionTerminee}`],
  ['27-mon-compte', COMPTES.client, '/compte'],
  ['28-notifications', COMPTES.client, '/notifications'],
];

const ecransArtisan = (e: Etat): [string, string, string][] => [
  ['40-accueil-artisan', COMPTES.artisan, '/'],
  ['41-demandes-disponibles', COMPTES.artisan, '/artisan/demandes'],
  ['42-demande-artisan', COMPTES.artisan, `/artisan/demandes/${e.demandeDisponible}`],
  ['43-mes-offres', COMPTES.artisan, '/artisan/offres'],
  ['43b-offre-envoyee', COMPTES.artisan, `/artisan/offres/${e.offreEnvoyee}`],
  ['44-missions-artisan', COMPTES.artisan, '/artisan/missions'],
  ['45-mission-artisan', COMPTES.artisan, `/artisan/missions/${e.mission}`],
  ['46-paiements-artisan', COMPTES.artisan, '/artisan/paiements'],
  ['47-versements-artisan', COMPTES.artisan, '/artisan/versements'],
  ['47b-versement-artisan', COMPTES.artisan, `/artisan/versements/${e.missionVersee}`],
  ['48-profil-artisan', COMPTES.artisan, '/artisan/profil'],
  ['49-artisan-non-verifie', COMPTES.nouvelArtisan, '/artisan/demandes'],
  ['50-profil-non-verifie', COMPTES.nouvelArtisan, '/artisan/profil'],
];

const PAGES_ADMIN = ['artisans', 'comptes', 'demandes', 'offres', 'missions', 'avis', 'messages'];
const PAGES_ARGENT = ['paiements', 'versements', 'comptes-versement', 'journal'];
const ecransAdmin = (e: Etat): [string, string, string][] => [
  ['60-accueil-admin', ADMIN, '/'],
  ...[...PAGES_ADMIN, ...PAGES_ARGENT].map((nom, rang): [string, string, string] => [
    `${61 + rang}-admin-${nom}`,
    ADMIN,
    `/admin/${nom}`,
  ]),
  ['80-artisan-a-verifier', ADMIN, `/admin/artisans/${e.artisanAVerifier}`],
  ['81-compte', ADMIN, `/admin/comptes/${e.compte}`],
  ['82-paiement', ADMIN, `/admin/paiements/${e.paiement}`],
];

const ecrans = (e: Etat) => [
  ...ecransPublics,
  ...ecransClient(e),
  ...ecransArtisan(e),
  ...ecransAdmin(e),
];

test('captures de chaque écran', async ({ browser }) => {
  test.setTimeout(900_000);
  const releves = [];
  // ECRANS=05 ne photographie que les écrans dont le nom contient ce motif.
  const choisis = ecrans(etat).filter(([nom]) => nom.match(process.env.ECRANS ?? ''));
  for (const [nom, compte, chemin] of choisis) {
    // Chaque capture vient d'une adresse différente : le serveur limite le débit par adresse.
    const contexte = await browser.newContext({
      locale: 'fr-FR',
      timezoneId: 'Europe/Paris',
      extraHTTPHeaders: { 'X-Forwarded-For': `198.19.2.${(visiteur += 1)}` },
    });
    const page = await contexte.newPage();
    await ouvrir(page, compte);
    releves.push(...(await capturer(page, nom, chemin)));
    await contexte.close();
    // Le serveur accepte 120 requêtes par minute et par compte : on laisse passer le temps.
    if (compte) await new Promise((suite) => setTimeout(suite, 6_000));
  }
  writeFileSync(`${DOSSIER}/releve.json`, JSON.stringify(releves, null, 1));
});
