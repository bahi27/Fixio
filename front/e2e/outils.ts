import AxeBuilder from '@axe-core/playwright';
import { expect } from '@playwright/test';
import type { Browser, Page } from '@playwright/test';
import { motsInterditsDans } from '../src/textes/mots-interdits';

export const MOT_DE_PASSE = 'quatre mots faciles a retenir';

export interface Personne {
  prenom: string;
  nom: string;
  telephone: string;
  email: string;
}

const hasard = (maximum: number) => Math.floor(Math.random() * maximum);

export const personne = (prenom: string, telephone: string): Personne => ({
  prenom,
  nom: 'Essai',
  telephone,
  email: `${prenom.toLowerCase()}-${Date.now()}-${hasard(1_000_000)}@exemple.fr`,
});

/**
 * Nouveau visiteur, avec ses propres cookies et sa propre adresse IP : le serveur limite les essais par
 * adresse, et les limites restent celles de la production.
 */
export async function nouveauVisiteur(navigateur: Browser): Promise<Page> {
  const ip = `198.18.${hasard(256)}.${1 + hasard(254)}`;
  const contexte = await navigateur.newContext({ extraHTTPHeaders: { 'X-Forwarded-For': ip } });
  return contexte.newPage();
}

export async function inscrire(page: Page, qui: Personne, role: 'client' | 'artisan') {
  await page.goto('/inscription');
  await page.getByLabel(role === 'client' ? /Un client/ : /Un artisan/).check();
  await page.getByLabel('Prénom').fill(qui.prenom);
  await page.getByLabel('Nom', { exact: true }).fill(qui.nom);
  await page.getByLabel(/Téléphone/).fill(qui.telephone);
  await page.getByLabel('Adresse e-mail').fill(qui.email);
  await page.getByLabel('Mot de passe', { exact: true }).fill(MOT_DE_PASSE);
  await page.getByRole('button', { name: 'Créer mon compte' }).click();
  await expect(page.getByText('Votre compte est créé.')).toBeVisible();
}

export async function connecter(page: Page, email: string, motDePasse: string) {
  await page.goto('/connexion');
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Mot de passe', { exact: true }).fill(motDePasse);
  await page.getByRole('button', { name: 'Se connecter' }).click();
}

/** Le visage de la personne connectée, qui ouvre son menu. */
export const visage = (page: Page) =>
  page.getByRole('banner').getByRole('button', { name: /^Menu de / });

export async function choisirDansLeMenuDuCompte(page: Page, entree: string) {
  await visage(page).click();
  await page.getByRole('menuitem', { name: entree }).click();
}

/** Aucune violation des règles WCAG A et AA, et un seul titre principal. */
export async function verifierAccessibilite(page: Page) {
  await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);
  await expect(page.getByText('Chargement en cours…')).toHaveCount(0);
  const regles = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
  const { violations } = await new AxeBuilder({ page }).withTags(regles).analyze();
  expect(violations.map(({ id, nodes }) => `${id} : ${nodes[0]?.html}`)).toEqual([]);
}

/** Aucun mot technique dans le texte que la personne voit. */
export async function verifierVocabulaire(page: Page) {
  const texte = await page.locator('body').innerText();
  expect(motsInterditsDans(texte), page.url()).toEqual([]);
}

/** Compte administrateur créé par le serveur à son démarrage, à partir des mêmes variables. */
export function administrateur() {
  const email = process.env.BAHI27_ADMIN_EMAIL;
  const motDePasse = process.env.BAHI27_ADMIN_MOT_DE_PASSE;
  if (!email || !motDePasse) {
    throw new Error('Définissez BAHI27_ADMIN_EMAIL et BAHI27_ADMIN_MOT_DE_PASSE');
  }
  return { email, motDePasse };
}

/** SIRET fictif dont la clé de contrôle est juste. */
export function siret(): string {
  const debut = Array.from({ length: 13 }, () => hasard(10));
  const somme = debut.reduce((total, chiffre, rang) => {
    const double = rang % 2 === 0 ? chiffre * 2 : chiffre;
    return total + (double > 9 ? double - 9 : double);
  }, 0);
  return [...debut, (10 - (somme % 10)) % 10].join('');
}

/** Jour au format des champs date, dans n jours. */
export const dans = (jours: number) =>
  new Date(Date.now() + jours * 86_400_000).toISOString().slice(0, 10);

/** Petite image PNG valide. */
export const PHOTO = {
  name: 'evier.png',
  mimeType: 'image/png',
  buffer: Buffer.from(
    'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==',
    'base64',
  ),
};

/** Petit document PDF reconnu à sa signature, comme le serveur le contrôle. */
export const KBIS = {
  name: 'kbis.pdf',
  mimeType: 'application/pdf',
  buffer: Buffer.from(
    '%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%EOF\n',
  ),
};
