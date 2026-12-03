import { expect, test } from '@playwright/test';
import { connecter, nouveauVisiteur, verifierAccessibilite } from './outils';

for (const chemin of ['/', '/connexion', '/inscription', '/inconnue']) {
  test(`la page ${chemin} est accessible, sans erreur ni débordement`, async ({ page }) => {
    const refus: string[] = [];
    page.on('console', (ligne) => {
      if (ligne.text().includes('Content Security Policy')) refus.push(ligne.text());
    });
    page.on('pageerror', (erreur) => refus.push(erreur.message));
    for (const width of [1280, 320]) {
      await page.setViewportSize({ width, height: 800 });
      await page.goto(chemin);
      await verifierAccessibilite(page);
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
