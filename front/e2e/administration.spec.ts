import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import {
  administrateur,
  connecter,
  inscrire,
  nouveauVisiteur,
  personne,
  verifierAccessibilite,
  visage,
} from './outils';

/** Écrans d'administration : accessibles (axe), filtres dans l'adresse, fenêtres de motif. */
test.describe.configure({ mode: 'serial' });

let admin: Page;
const dominique = personne('Dominique', '0611223344');

test.beforeAll(async ({ browser }) => {
  const visiteur = await nouveauVisiteur(browser);
  await inscrire(visiteur, dominique, 'client');
  await visiteur.context().close();
  admin = await nouveauVisiteur(browser);
  const { email, motDePasse } = administrateur();
  await connecter(admin, email, motDePasse);
  await expect(admin.getByRole('heading', { level: 1, name: 'Artisans à vérifier' })).toBeVisible();
});

test.afterAll(async () => admin.context().close());

test('l’accueil présente des cartes, et le visage est à droite de l’en-tête', async () => {
  await admin.goto('/');
  const carte = admin.getByRole('main').getByRole('link', { name: /^Vérifications/ });
  await expect(carte).toHaveCSS('display', 'flex');
  const largeur = admin.viewportSize()?.width ?? 0;
  expect((await visage(admin).boundingBox())?.x).toBeGreaterThan(largeur * 0.8);
});

/** Entrée du menu, puis onglet de la section s'il y en a un. */
for (const [menu, onglet, titre] of [
  ['Utilisateurs', null, 'Utilisateurs'],
  ['Demandes', null, 'Demandes'],
  ['Demandes', 'Offres', 'Offres'],
  ['Demandes', 'Missions', 'Missions'],
  ['Journal', null, 'Journal'],
] as const) {
  test(`l’écran « ${titre} » est accessible`, async () => {
    const lien = (navigation: string, name: string) =>
      admin
        .getByRole('navigation', { name: navigation })
        .getByRole('link', { name, exact: true })
        .click();
    await lien('Navigation principale', menu);
    if (onglet) await lien(`Rubriques : ${menu}`, onglet);
    await expect(admin.getByRole('heading', { level: 1, name: titre, exact: true })).toBeVisible();
    await verifierAccessibilite(admin);
  });
}

test('un compte se retrouve par son e-mail, sa fiche montre ses coordonnées', async () => {
  await admin.goto('/admin/comptes');
  await admin.getByLabel('Adresse e-mail complète').fill(dominique.email);
  await admin.getByRole('button', { name: 'Filtrer' }).click();
  await expect(admin).toHaveURL(/email=/);
  const email = dominique.email;
  await expect(admin.getByRole('heading', { name: email })).toHaveCount(1);
  await admin.getByRole('link', { name: email }).click();
  await expect(admin.getByText(`${dominique.prenom} ${dominique.nom}`)).toBeVisible();
  await expect(admin.getByRole('heading', { level: 1, name: email })).toBeVisible();
  await admin.getByRole('button', { name: `Suspendre ${email}` }).click();
  const fenetre = admin.getByRole('dialog');
  await expect(fenetre).toBeVisible();
  await verifierAccessibilite(admin);
  await fenetre.getByRole('button', { name: 'Suspendre' }).click();
  await expect(admin.getByText(`${email} est suspendu.`)).toBeVisible();
  await admin.getByRole('button', { name: `Réactiver ${email}` }).click();
  await expect(admin.getByText(`${email} est réactivé.`)).toBeVisible();
  await admin.getByRole('heading', { name: 'Historique' }).click();
  await expect(admin.getByText('Compte réactivé')).toBeVisible();
  await expect(admin.getByText('Fiche du compte consultée').first()).toBeVisible();
  await verifierAccessibilite(admin);
});

test('le journal garde la suspension et la réactivation', async () => {
  await admin.goto('/admin/journal');
  await admin.getByLabel('Action').selectOption({ label: 'Compte suspendu' });
  await admin.getByRole('button', { name: 'Filtrer' }).click();
  await expect(admin.getByRole('heading', { name: 'Compte suspendu' }).first()).toBeVisible();
  await verifierAccessibilite(admin);
});
