import { readFile } from 'node:fs/promises';
import { expect, test } from '@playwright/test';
import {
  MOT_DE_PASSE,
  choisirDansLeMenuDuCompte,
  connecter,
  inscrire,
  nouveauVisiteur,
  personne,
  verifierAccessibilite,
} from './outils';

/** Comptes et RGPD : liens par e-mail, mon compte, export, suppression, pages légales. */

test('les pages légales sont liées en pied de page et marquées comme modèles', async ({ page }) => {
  await page.goto('/');
  const pied = page.getByRole('navigation', { name: 'Informations légales' });
  for (const [lien, titre] of [
    ['Conditions d’utilisation', 'Conditions générales d’utilisation'],
    ['Confidentialité', 'Politique de confidentialité'],
    ['Mentions légales', 'Mentions légales'],
  ] as const) {
    await pied.getByRole('link', { name: lien }).click();
    await expect(page.getByRole('heading', { level: 1, name: titre })).toBeVisible();
    await expect(
      page.getByText(/MODÈLE — texte provisoire à faire valider par un juriste/),
    ).toBeVisible();
  }
});

test('mot de passe oublié : même réponse pour une adresse inconnue', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  await page.goto('/connexion');
  await page.getByRole('link', { name: 'Mot de passe oublié ?' }).click();
  await page.getByLabel('Adresse e-mail du compte').fill('personne-inconnue@exemple.fr');
  await page.getByRole('button', { name: 'Recevoir un lien' }).click();
  await expect(page.getByText(/Si un compte utilise cette adresse/)).toBeVisible();
  await verifierAccessibilite(page);
  await page.context().close();
});

test('un lien de confirmation inconnu est refusé clairement', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  await page.goto('/confirmation-email#jeton=CeJetonNExistePasDuToutEnBase');
  await page.getByRole('button', { name: 'Confirmer' }).click();
  await expect(page.getByRole('alert')).toContainText('Ce lien n');
  await verifierAccessibilite(page);
  await page.context().close();
});

test('un client exporte ses données puis supprime son compte', async ({ browser }) => {
  const page = await nouveauVisiteur(browser);
  const sacha = personne('Sacha', '0622334455');
  await inscrire(page, sacha, 'client');
  await choisirDansLeMenuDuCompte(page, 'Mon compte');
  await expect(page.getByRole('heading', { level: 1, name: 'Mon compte' })).toBeVisible();
  await expect(page.getByText(/Adresse non confirmée/)).toBeVisible();
  await verifierAccessibilite(page);
  await page.getByRole('button', { name: 'Renvoyer le lien de confirmation' }).click();
  await expect(page.getByText('Lien envoyé. Il est valable 48 heures.')).toBeVisible();

  const telechargement = page.waitForEvent('download');
  await page.getByRole('link', { name: 'Télécharger mes données' }).click();
  const fichier = await (await telechargement).path();
  const export_ = JSON.parse(await readFile(fichier, 'utf8'));
  expect(export_.compte.email).toBe(sacha.email);
  expect(JSON.stringify(export_)).not.toContain('motDePasse');

  await page.getByLabel('Mot de passe actuel').fill(MOT_DE_PASSE);
  await page.getByRole('button', { name: 'Supprimer définitivement mon compte' }).click();
  await expect(page.getByText('Votre compte est supprimé.')).toBeVisible();
  await connecter(page, sacha.email, MOT_DE_PASSE);
  await expect(page.getByRole('alert')).toBeVisible();
  await page.context().close();
});
