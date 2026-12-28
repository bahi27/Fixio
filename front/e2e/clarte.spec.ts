import { expect, test } from '@playwright/test';
import type { Browser, Locator, Page } from '@playwright/test';
import { COMPTES, MOT_DE_PASSE, preparer } from '../captures/donnees';
import type { Etat } from '../captures/donnees';
import {
  PHOTO,
  administrateur,
  connecter,
  inscrire,
  nouveauVisiteur,
  personne,
  verifierAccessibilite,
  verifierVocabulaire,
  visage,
} from './outils';

/** Clarté des écrans : champs obligatoires conformes à l'API, titres, largeurs, taille des boutons. */

const API = process.env.BAHI27_API ?? 'http://localhost:8080';
const LARGEURS = [390, 768, 1280];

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
  await expect(visage(page)).toBeVisible();
  return page;
}

/** Champs que le site remplit lui-même : la personne ne les voit pas. */
const REMPLIS_PAR_LE_SITE: Record<string, string[]> = {
  AdresseRequete: ['pays', 'parDefaut'],
  ReinitialisationRequete: ['jeton'],
  // N'apparaît qu'avec le métier Autre, et y est obligatoire : vérifié par le test des tuiles.
  DemandeRequete: ['precisionMetier'],
  SpecialiteRequete: ['precisionMetier'],
};
/** Nom du champ dans la page quand il diffère de celui de l'API. */
const NOMS: Record<string, Record<string, string>> = {
  // Un seul budget dans la page, envoyé en minimum et en maximum.
  DemandeRequete: { budgetMinCentimes: 'budgetCentimes', budgetMaxCentimes: 'budgetCentimes' },
};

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

/** « Continuer » ouvre l'étape suivante quand les champs visibles sont bons. */
async function allerALEtapeProbleme(page: Page) {
  await page.getByLabel('Métier').selectOption({ index: 1 });
  await page.getByRole('button', { name: 'Continuer' }).click();
}

async function allerALEtapeAdresse(page: Page) {
  const continuer = page.getByRole('button', { name: 'Continuer' });
  await allerALEtapeProbleme(page);
  await page.getByLabel('Titre').fill('Fuite sous l’évier');
  await page.getByLabel('Description').fill('L’eau coule depuis hier soir.');
  await continuer.click();
}

test('les formulaires du client marquent les champs obligatoires de l’API', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto('/demandes/nouvelle');
  await verifierChamps(page, 'DemandeRequete');
  await allerALEtapeAdresse(page);
  await page.getByLabel('Adresse', { exact: true }).selectOption({ label: 'Une autre adresse' });
  await verifierChamps(page, 'AdresseRequete');
  await page.goto(`/missions/${etat.missionPayee}#avis`);
  await verifierChamps(page, 'AvisRequete');
  await page.goto('/compte');
  await verifierChamps(page.locator('.zone-danger'), 'SuppressionCompteRequete');
  await page.getByRole('button', { name: /^Modifier.*E-mail/ }).click();
  await verifierChamps(page.locator('.informations-compte'), 'ChangementEmailRequete');
  await page.context().close();
});

test('les formulaires de l’artisan marquent les champs obligatoires de l’API', async ({
  browser,
}) => {
  const page = await ouvrirSession(browser, 'artisan');
  await page.goto(`/artisan/demandes/${etat.demandeDisponible}`);
  await page.getByRole('button', { name: 'Proposer une offre' }).click();
  await verifierChamps(page.getByRole('dialog'), 'OffreRequete');
  await page.goto('/artisan/profil');
  await page.getByRole('button', { name: /^Modifier.*Mes métiers/ }).click();
  await verifierChamps(page, 'SpecialiteRequete');
  await page.goto(`/artisan/missions/${etat.mission}`);
  await page.getByRole('button', { name: 'Changer la date' }).click();
  await verifierChamps(page.getByRole('dialog'), 'PlanificationRequete');
  await page.context().close();
});

test('un artisan sans profil voit les champs obligatoires du profil', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  await page.route('**/api/artisans/moi/profil', (route) =>
    route.fulfill({ status: 404, json: { message: 'Profil artisan introuvable' } }),
  );
  await connecter(page, COMPTES.nouvelArtisan, MOT_DE_PASSE);
  await expect(visage(page)).toBeVisible();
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
  await page.goto(`/admin/comptes/${etat.compte}`);
  await page.getByRole('button', { name: /^Suspendre / }).click();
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
    `/demandes/${e.demandeBrouillon}`,
    `/demandes/${e.demandeAvecOffres}/offres/${e.offreRecue}`,
    '/missions',
    `/missions/${e.mission}`,
    `/missions/${e.missionTerminee}`,
    `/missions/${e.missionPayee}`,
    '/compte',
    '/notifications',
  ],
  artisan: (e) => [
    '/',
    '/artisan/demandes',
    `/artisan/demandes/${e.demandeDisponible}`,
    '/artisan/offres',
    `/artisan/offres/${e.offreEnvoyee}`,
    '/artisan/missions',
    `/artisan/missions/${e.mission}`,
    `/artisan/missions/${e.missionPayee}`,
    '/artisan/profil',
  ],
  admin: (e) => [
    '/',
    '/admin/artisans',
    `/admin/artisans/${e.artisanAVerifier}`,
    '/admin/comptes',
    `/admin/comptes/${e.compte}`,
    '/admin/demandes',
    '/admin/offres',
    '/admin/missions',
    '/admin/avis',
    '/admin/messages',
    '/admin/journal',
  ],
};

for (const role of ['client', 'artisan', 'admin'] as const) {
  test(`chaque écran ${role} a son titre, tient dans la page et passe axe`, async ({ browser }) => {
    // Une attente d'une minute au plus, si la limite de requêtes est atteinte (voir ouvrirEcran).
    test.setTimeout(420_000);
    const page = await ouvrirSession(browser, role);
    const titres: string[] = [];
    for (const chemin of ecrans[role](etat)) {
      await page.setViewportSize({ width: 1280, height: 860 });
      await ouvrirEcran(page, chemin);
      await verifierAccessibilite(page);
      if (role !== 'admin') await verifierVocabulaire(page);
      if (role !== 'admin') await verifierUnSeulPrincipal(page, chemin);
      titres.push(await page.title());
      await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);
      if (/\/\d+$/.test(chemin)) await verifierPageDeDetail(page, chemin);
      for (const width of LARGEURS) await verifierMiseEnPage(page, chemin, width);
      // Le serveur accepte 120 requêtes par minute et par compte.
      await page.waitForTimeout(7_000);
    }
    expect(new Set(titres).size, titres.join(' | ')).toBe(titres.length);
    await page.context().close();
  });
}

/**
 * Le test enchaîne les écrans d'un compte plus vite qu'une personne, juste après la préparation des
 * données. Si le serveur répond « Trop de tentatives » (120 requêtes par minute et par compte), on attend
 * la minute suivante et on recharge : la limite reste celle de la production.
 */
async function ouvrirEcran(page: Page, chemin: string) {
  await page.goto(chemin);
  await page.waitForLoadState('networkidle');
  if ((await page.getByText(/^Trop de tentatives/).count()) === 0) return;
  await page.waitForTimeout(61_000);
  await page.goto(chemin);
}

/** Un écran client ou artisan propose une seule action principale, ou aucune. */
async function verifierUnSeulPrincipal(page: Page, chemin: string) {
  const principaux = await page.locator('main .bouton-principal:visible').count();
  expect(principaux, chemin).toBeLessThanOrEqual(1);
}

/** Demande publiée : les offres d'abord, sans boîte « Prochaine étape » ni historique. */
const estUneDemandePubliee = async (page: Page) =>
  (await page.locator('.demande-offres').count()) > 0;

/** Gabarit des pages de détail : retour et niveaux de titres, plus la prochaine étape s'il y en a. */
async function verifierPageDeDetail(page: Page, chemin: string) {
  if (!(await estUneDemandePubliee(page))) await verifierProchaineEtape(page, chemin);
  await expect(page.locator('main .retour-liste'), chemin).toBeVisible();
  const niveaux = await page
    .locator('main :is(h1, h2, h3, h4):visible')
    .evaluateAll((titres) => titres.map((titre) => Number(titre.tagName[1])));
  const sauts = niveaux.filter((niveau, rang) => niveau > (niveaux[rang - 1] ?? 0) + 1);
  expect(sauts, `${chemin} : niveaux de titres ${niveaux}`).toEqual([]);
}

/** Prochaine étape en premier, un bouton principal au plus, historique replié en dernier. */
async function verifierProchaineEtape(page: Page, chemin: string) {
  const etape = page.getByRole('region', { name: 'Prochaine étape' });
  await expect(etape, chemin).toBeVisible();
  const principaux = page.locator('main .bouton-principal:visible');
  const attendu = (await etape.getByText('Rien à faire pour l’instant').count()) === 0 ? 1 : 0;
  await expect(principaux, chemin).toHaveCount(attendu);
  await expect(etape.locator('.bouton-principal:visible'), chemin).toHaveCount(attendu);
  const titres = page.locator('main h2:visible');
  await expect(titres.nth(0), chemin).toHaveText('Prochaine étape');
  await expect(titres.last(), chemin).toHaveText('Historique');
  // Une mission montre son rendez-vous dans une carte à part, sans section « Résumé ».
  if ((await page.locator('#resume').count()) > 0) {
    await expect(titres.nth(1), chemin).toHaveText('Résumé');
    const lignes = await page.locator('#resume dt').count();
    expect(lignes >= 4 && lignes <= 6, `${chemin} : ${lignes} lignes de résumé`).toBe(true);
  }
  await expect(page.getByText('Historique').locator('xpath=ancestor::details')).not.toHaveAttribute(
    'open',
  );
}

/** Rien ne dépasse de l'écran, et chaque commande fait au moins 44 px de haut. */
async function verifierMiseEnPage(page: Page, chemin: string, width: number) {
  await page.setViewportSize({ width, height: 860 });
  const releve = () =>
    page.evaluate(() => {
      const commandes = 'button, .bouton, .lien-menu, .onglets a, select, textarea, .champ input';
      return {
        largeur: document.documentElement.scrollWidth,
        petites: [...document.querySelectorAll<HTMLElement>(commandes)]
          .filter((e) => e.offsetParent && e.offsetHeight < 44)
          .map((e) => `${e.innerText || e.id} : ${e.offsetHeight} px`),
      };
    });
  await expect
    .poll(releve, { message: `${chemin} en ${width} px`, timeout: 2_000 })
    .toEqual({ largeur: width, petites: [] });
}

test('le menu indique la section courante, aussi sur une page de détail', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto(`/demandes/${etat.demandeAvecOffres}`);
  const menu = page.getByRole('navigation', { name: 'Navigation principale' });
  await expect(menu.locator('[aria-current]')).toHaveText('Mes demandes');
  await page.context().close();
});

test('l’historique s’ouvre à la demande, et une notification mène à sa section', async ({
  browser,
}) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto(`/missions/${etat.mission}`);
  await expect(page.getByText('Mission créée')).toBeHidden();
  await page.getByRole('heading', { name: 'Historique' }).click();
  await expect(page.getByText('Mission créée')).toBeVisible();
  await verifierAccessibilite(page);
  await page.goto(`/missions/${etat.mission}#messages`);
  await expect(page.getByRole('heading', { name: /^Messages avec / })).toBeFocused();
  await expect(page.getByLabel(/^Écrire à /)).toBeInViewport();
  await page.context().close();
});

test('chaque tuile de l’accueil ouvre le formulaire dans le bon domaine', async ({ browser }) => {
  const visiteur = await nouveauVisiteur(browser);
  await visiteur.goto('/');
  const region = visiteur.getByRole('region', { name: 'Quel est votre problème ?' });
  const tuiles = region.getByRole('link');
  await expect(tuiles.locator('strong')).toHaveText([
    'Plomberie',
    'Électricité',
    'Serrurerie',
    'Chauffage',
    'Peinture',
    'Menuiserie',
    'Électroménager',
    'Autre besoin',
  ]);
  const liens = await tuiles.evaluateAll((elements) =>
    elements.map((e) => [e.querySelector('strong')?.textContent, e.getAttribute('href')] as const),
  );
  const page = await ouvrirSession(browser, 'client');
  for (const [nom, lien] of liens) {
    await page.goto(lien ?? '');
    const choisi = page.getByLabel('Métier').locator('option:checked');
    await expect(choisi).toHaveText(nom === 'Autre besoin' ? 'Autre' : (nom ?? ''));
  }
  await expect(page.getByLabel('Précisez votre besoin')).toBeVisible();
  await page.context().close();
  await visiteur.context().close();
});

test('les photos s’ajoutent une à une sans effacer les précédentes', async ({ browser }) => {
  // Un compte à lui : le compte client des autres tests est déjà près de la limite de requêtes.
  const page = await nouveauVisiteur(browser);
  await inscrire(page, personne('Noa', '0611223344'), 'client');
  await page.goto('/demandes/nouvelle');
  await allerALEtapeProbleme(page);
  const champ = page.getByLabel(/^Photos/);
  const envoyees = () => champ.evaluate((saisie: HTMLInputElement) => saisie.files?.length);
  await champ.setInputFiles({ ...PHOTO, name: 'evier.png' });
  await champ.setInputFiles({ ...PHOTO, name: 'robinet.png' });
  await expect(page.getByText('2 photos choisies sur 5.')).toBeVisible();
  expect(await envoyees()).toBe(2);
  await verifierAccessibilite(page);
  await page.getByRole('button', { name: 'Retirer la photo evier.png' }).click();
  await expect(page.getByText('1 photo choisie sur 5.')).toBeVisible();
  await expect(page.getByText('robinet.png')).toBeVisible();
  expect(await envoyees()).toBe(1);
  await page.context().close();
});

test('le filtre par statut reste dans l’adresse et se retire', async ({ browser }) => {
  const page = await ouvrirSession(browser, 'client');
  await page.goto('/missions');
  await page.getByLabel('Statut').selectOption({ label: 'Annulée' });
  await page.getByRole('button', { name: 'Filtrer' }).click();
  await expect(page).toHaveURL(/statut=ANNULEE/);
  await expect(page.getByText('Aucun résultat avec ce statut.')).toBeVisible();
  await page.getByRole('link', { name: 'Tout afficher' }).click();
  await expect(page.getByRole('link', { name: /Mission n°/ }).first()).toBeVisible();
  await expect(page.getByLabel('Statut')).toHaveValue('');
  await page.context().close();
});
