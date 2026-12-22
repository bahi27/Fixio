import { expect, test } from '@playwright/test';
import { connecter, nouveauVisiteur, verifierAccessibilite, verifierVocabulaire } from './outils';

const PAGES_PUBLIQUES = [
  '/',
  '/connexion',
  '/inscription',
  '/inconnue',
  '/mot-de-passe-oublie',
  '/reinitialisation',
  '/confirmation-email',
  '/cgu',
  '/confidentialite',
  '/mentions-legales',
  '/contact',
  '/securite',
];

/** Elles gardent leurs termes juridiques. */
const PAGES_LEGALES = ['/cgu', '/confidentialite', '/mentions-legales'];

for (const chemin of PAGES_PUBLIQUES) {
  test(`la page ${chemin} est accessible, sans erreur ni débordement`, async ({ page }) => {
    const refus: string[] = [];
    page.on('console', (ligne) => {
      if (ligne.text().includes('Content Security Policy')) refus.push(ligne.text());
    });
    page.on('pageerror', (erreur) => refus.push(erreur.message));
    for (const width of [1280, 390, 320]) {
      await page.setViewportSize({ width, height: 800 });
      await page.goto(chemin);
      await verifierAccessibilite(page);
      if (!PAGES_LEGALES.includes(chemin)) await verifierVocabulaire(page);
      const largeur = await page.evaluate(() => document.documentElement.scrollWidth);
      expect(largeur).toBeLessThanOrEqual(width);
    }
    expect(refus).toEqual([]);
  });
}

test('le clavier suffit pour passer l’en-tête et remplir un formulaire', async ({ page }) => {
  await page.goto('/connexion');
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Aller au contenu' })).toBeFocused();
  await page.keyboard.press('Enter');
  await page.keyboard.press('Tab');
  await expect(page.getByLabel('Adresse e-mail')).toBeFocused();
  const contour = await page
    .getByLabel('Adresse e-mail')
    .evaluate((champ) => getComputedStyle(champ).outlineColor);
  expect(contour).toBe('rgb(245, 184, 0)');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('alert')).toBeFocused();
  await verifierAccessibilite(page);
});

test('le bouton œil affiche puis masque le mot de passe, au clavier', async ({ page }) => {
  for (const chemin of ['/connexion', '/inscription']) {
    await page.goto(chemin);
    const champ = page.getByLabel('Mot de passe', { exact: true });
    const oeil = page.getByRole('button', { name: 'Afficher le mot de passe' });
    await champ.fill('un secret');
    await champ.focus();
    await page.keyboard.press('Tab');
    await expect(oeil).toBeFocused();
    await page.keyboard.press('Enter');
    await expect(champ).toHaveAttribute('type', 'text');
    await expect(oeil).toHaveAttribute('aria-pressed', 'true');
    await page.keyboard.press('Space');
    await expect(champ).toHaveAttribute('type', 'password');
    await expect(oeil).toHaveAttribute('aria-pressed', 'false');
  }
});

test('une erreur de connexion, puis trop d’essais, sont expliqués', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  await connecter(page, 'personne@exemple.fr', 'mauvais mot de passe');
  await expect(page.getByRole('alert')).toContainText('est incorrect');
  const bouton = page.getByRole('button', { name: 'Se connecter' });
  for (let essai = 2; essai <= 6; essai += 1) {
    const reponse = page.waitForResponse('**/api/auth/connexion');
    await bouton.click();
    await reponse;
  }
  await expect(page.getByRole('alert')).toContainText('Trop de tentatives. Réessayez dans');
  await page.context().close();
});

test('sur un téléphone, le menu se replie et s’ouvre au clavier', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 800 });
  await page.goto('/connexion');
  const menu = page.getByRole('button', { name: 'Menu' });
  const lien = page.getByRole('banner').getByRole('link', { name: 'Déposer une demande' });
  await expect(lien).toBeHidden();
  await menu.focus();
  await page.keyboard.press('Enter');
  await expect(menu).toHaveAttribute('aria-expanded', 'true');
  await expect(lien).toBeVisible();
  await verifierAccessibilite(page);
  await lien.focus();
  await page.keyboard.press('Escape');
  await expect(lien).toBeHidden();
  await expect(menu).toBeFocused();
});

test('la présentation mène à ses parties, à la page Sécurité et aux pages du pied', async ({
  page,
}) => {
  await page.goto('/connexion');
  const enTete = page.getByRole('banner');
  await enTete.getByRole('link', { name: 'Comment ça marche' }).click();
  await expect(page.getByRole('heading', { name: 'Comment ça marche' })).toBeFocused();
  await enTete.getByRole('link', { name: 'Pour les artisans' }).click();
  await expect(page.getByRole('heading', { name: 'Vous êtes artisan ?' })).toBeFocused();
  await page.getByRole('link', { name: 'En savoir plus sur la sécurité' }).click();
  await expect(
    page.getByRole('heading', { level: 1, name: 'Sécurité et confiance' }),
  ).toBeVisible();
  const pied = page.getByRole('contentinfo');
  await expect(pied).toContainText('© Coup de Pro');
  await expect(pied.getByRole('link', { name: 'contact@coupdepro.com' })).toHaveAttribute(
    'href',
    'mailto:contact@coupdepro.com',
  );
  for (const nom of ['Conditions d’utilisation', 'Confidentialité', 'Mentions légales', 'Contact'])
    await expect(pied.getByRole('link', { name: nom, exact: true })).toBeVisible();
});

test('une tuile demande la connexion, puis ouvre le formulaire', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('main').getByRole('link', { name: 'Plomberie' }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Se connecter' })).toBeVisible();
});

test('le site porte le nom, le logo, la police et les icônes de Coup de Pro', async ({ page }) => {
  await page.goto('/cgu');
  await expect(page).toHaveTitle('Conditions générales d’utilisation | Coup de Pro');
  const logo = page.getByRole('banner').getByRole('link', { name: 'Coup de Pro' });
  await expect(logo).toHaveText('Coup de Pro');
  await expect(page.getByRole('contentinfo').getByRole('link', { name: 'Coup de Pro' })).toHaveText(
    'Coup de Pro',
  );
  expect(
    await page.evaluate(async () => {
      await document.fonts.ready;
      return [...document.fonts].some(({ status }) => status === 'loaded');
    }),
  ).toBe(true);
  const manifeste = await (await page.request.get('/manifest.json')).json();
  expect(manifeste).toMatchObject({ name: 'Coup de Pro', theme_color: '#c2410c' });
  for (const icone of ['/favicon.svg', '/apple-touch-icon.png', manifeste.icons[0].src]) {
    expect((await page.request.get(icone)).headers()['content-type']).toContain('image/');
  }
  await page.setViewportSize({ width: 320, height: 800 });
  await expect(logo.getByText('Coup de')).toBeHidden();
  await logo.click();
  await expect(page).toHaveURL('/');
});
