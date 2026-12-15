import { expect, test } from '@playwright/test';
import type { Browser, Locator, Page } from '@playwright/test';
import { COMPTES, MOT_DE_PASSE, preparer } from '../captures/donnees';
import type { Etat } from '../captures/donnees';
import { administrateur, connecter, nouveauVisiteur, verifierAccessibilite } from './outils';

/** Clarté des écrans : champs obligatoires conformes à l'API, titres, largeurs, taille des boutons. */

const API = process.env.BAHI27_API ?? 'http://localhost:8080';
const LARGEURS = [360, 768, 1280];

interface Schema {
  required?: string[];
  properties: Record<string, unknown>;
}

let etat: Etat;
let schemas: Record<string, Schema>;

test.beforeAll(async ({ playwright, browser }) => {
  const api = await playwright.request.newContext({ baseURL: API });
  schemas = (await (await api.get('/v3/api-docs')).json()).components.schemas;
  const { email, motDePasse } = administrateur();
  etat = await preparer(api, browser, [email, motDePasse]);
  await api.dispose();
});

async function ouvrirSession(browser: Browser, compte: 'admin' | keyof typeof COMPTES) {
  const page = await nouveauVisiteur(browser);
  const { email, motDePasse } =
    compte === 'admin' ? administrateur() : { email: COMPTES[compte], motDePasse: MOT_DE_PASSE };
  await connecter(page, email, motDePasse);
  await expect(page.getByRole('button', { name: 'Se déconnecter' })).toBeAttached();
  return page;
}

/** Champs que le site remplit lui-même : la personne ne les voit pas. */
const REMPLIS_PAR_LE_SITE: Record<string, string[]> = {
  AdresseRequete: ['pays', 'parDefaut'],
  ReinitialisationRequete: ['jeton'],
};
/** Nom du champ dans la page quand il diffère de celui de l'API. */
const NOMS: Record<string, Record<string, string>> = { MessageRequete: { contenu: 'message' } };

/** Chaque champ obligatoire de l'API porte l'étoile et `required` ; aucun facultatif ne les porte. */
async function verifierChamps(page: Page | Locator, nomSchema: string) {
  const schema = schemas[nomSchema];
  if (!schema) throw new Error(`Schéma absent de l'API : ${nomSchema}`);
  const racine = 'page' in page ? page.page() : page;
  const ignores = REMPLIS_PAR_LE_SITE[nomSchema] ?? [];
  for (const champ of Object.keys(schema.properties).filter((nom) => !ignores.includes(nom))) {
    const nom = NOMS[nomSchema]?.[champ] ?? champ;
    const saisie = page.locator(`.champ [name="${nom}"], .etape [name="${nom}"]`).first();
    const bloc = page
      .locator('.champ, .etape')
      .filter({ has: racine.locator(`[name="${nom}"]`) })
      .last();
    const obligatoire = schema.required?.includes(champ) ?? false;
    const message = `${nomSchema}.${champ} obligatoire : ${obligatoire}`;
    await expect(saisie, message).toHaveJSProperty('required', obligatoire);
    await expect(bloc.locator('.etoile'), message).toHaveCount(obligatoire ? 1 : 0);
    if (!obligatoire) await expect(bloc, message).toContainText('(facultatif)');
  }
  await expect(page.getByText('Champ obligatoire', { exact: false }).first()).toBeVisible();
}

test('les formulaires ouverts à tous marquent les champs obligatoires de l’API', async ({
  page,
}) => {
  for (const [chemin, schema] of [
    ['/inscription', 'InscriptionRequete'],
    ['/connexion', 'ConnexionRequete'],
    ['/mot-de-passe-oublie', 'MotDePasseOublieRequete'],
    ['/reinitialisation#jeton=UnJetonQuiNExistePas', 'ReinitialisationRequete'],
  ] as const) {
    await page.goto(chemin);
    await verifierChamps(page, schema);
  }
});

test('les formulaires du client marquent les champs obligatoires de l’API', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto('/demandes/nouvelle');
  await verifierChamps(page, 'DemandeRequete');
  await page.getByLabel('Adresse', { exact: true }).selectOption({ label: 'Une autre adresse' });
  await verifierChamps(page, 'AdresseRequete');
  await page.goto(`/missions/${etat.mission}`);
  await verifierChamps(page, 'MessageRequete');
  await page.goto(`/missions/${etat.missionTerminee}`);
  await verifierChamps(page, 'AvisRequete');
  await page.goto('/compte');
  await verifierChamps(page, 'SuppressionCompteRequete');
  await page.context().close();
});

test('les formulaires de l’artisan marquent les champs obligatoires de l’API', async ({
  browser,
}) => {
  const page = await ouvrirSession(browser, 'artisan');
  await page.goto(`/artisan/demandes/${etat.demandeDisponible}`);
  await verifierChamps(page, 'OffreRequete');
  await page.goto('/artisan/profil');
  await verifierChamps(page, 'SpecialiteRequete');
  await page.goto(`/artisan/missions/${etat.mission}`);
  await verifierChamps(page, 'PlanificationRequete');
  await page.context().close();
});

test('un artisan sans profil voit les champs obligatoires du profil', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  await page.route('**/api/artisans/moi/profil', (route) =>
    route.fulfill({ status: 404, json: { message: 'Profil artisan introuvable' } }),
  );
  await connecter(page, COMPTES.nouvelArtisan, MOT_DE_PASSE);
  await expect(page.getByRole('button', { name: 'Se déconnecter' })).toBeAttached();
  await page.goto('/artisan/profil');
  await verifierChamps(page, 'CreationProfilArtisanRequete');
  await page.context().close();
});

test('les motifs de l’administration suivent l’API', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'admin');
  await page.goto('/admin/missions?statut=PLANIFIEE');
  await page
    .getByRole('button', { name: /^Annuler la mission n°/ })
    .first()
    .click();
  await verifierChamps(page.getByRole('dialog'), 'AnnulationMissionRequete');
  await page.goto('/admin/comptes?role=CLIENT&statut=ACTIF');
  await page
    .getByRole('button', { name: /^Suspendre / })
    .first()
    .click();
  const motif = page.getByRole('dialog').locator('[name="motif"]');
  await expect(motif).toHaveJSProperty('required', false);
  await expect(page.getByRole('dialog').locator('.etoile')).toHaveCount(0);
  await page.context().close();
});

const ecrans: Record<'client' | 'artisan' | 'admin', (e: Etat) => string[]> = {
  client: (e) => [
    '/',
    '/demandes',
    '/demandes/nouvelle',
    `/demandes/${e.demandeAvecOffres}`,
    '/missions',
    `/missions/${e.mission}`,
    '/compte',
    '/notifications',
  ],
  artisan: (e) => [
    '/',
    '/artisan/demandes',
    `/artisan/demandes/${e.demandeDisponible}`,
    '/artisan/offres',
    '/artisan/missions',
    `/artisan/missions/${e.mission}`,
    '/artisan/versements',
    '/artisan/paiements',
    '/artisan/profil',
  ],
  admin: () => [
    '/',
    '/admin/artisans',
    '/admin/comptes',
    '/admin/demandes',
    '/admin/offres',
    '/admin/missions',
    '/admin/avis',
    '/admin/messages',
    '/admin/paiements',
    '/admin/versements',
    '/admin/comptes-versement',
    '/admin/journal',
  ],
};

for (const role of ['client', 'artisan', 'admin'] as const) {
  test(`chaque écran ${role} a son titre, tient dans la page et passe axe`, async ({ browser }) => {
    test.setTimeout(180_000);
    const page = await ouvrirSession(browser, role);
    const titres: string[] = [];
    for (const chemin of ecrans[role](etat)) {
      await page.setViewportSize({ width: 1280, height: 860 });
      await page.goto(chemin);
      await verifierAccessibilite(page);
      titres.push(await page.getByRole('heading', { level: 1 }).innerText());
      for (const width of LARGEURS) await verifierMiseEnPage(page, chemin, width);
      // Le serveur accepte 120 requêtes par minute et par compte.
      await page.waitForTimeout(4_000);
    }
    expect(new Set(titres).size, titres.join(' | ')).toBe(titres.length);
    await page.context().close();
  });
}

/** Rien ne dépasse de l'écran, et chaque commande fait au moins 48 px de haut. */
async function verifierMiseEnPage(page: Page, chemin: string, width: number) {
  await page.setViewportSize({ width, height: 860 });
  const releve = await page.evaluate(() => {
    const commandes = 'button, .bouton, .lien-menu, .onglets a, select, textarea, .champ input';
    return {
      largeur: document.documentElement.scrollWidth,
      petites: [...document.querySelectorAll<HTMLElement>(commandes)]
        .filter((e) => e.offsetParent && e.offsetHeight < 48)
        .map((e) => `${e.innerText || e.id} : ${e.offsetHeight} px`),
    };
  });
  expect(releve, `${chemin} en ${width} px`).toEqual({ largeur: width, petites: [] });
}

test('le menu indique la section courante, aussi sur une page de détail', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto(`/demandes/${etat.demandeAvecOffres}`);
  const menu = page.getByRole('navigation', { name: 'Navigation principale' });
  await expect(menu.locator('[aria-current]')).toHaveText('Mes demandes');
  await page.context().close();
});
