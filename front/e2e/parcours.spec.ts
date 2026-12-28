import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import {
  KBIS,
  PHOTO,
  administrateur,
  choisirDansLeMenuDuCompte,
  connecter,
  dans,
  inscrire,
  nouveauVisiteur,
  personne,
  siret,
  verifierAccessibilite,
} from './outils';

/** Un même dossier, de l'inscription à la fin des travaux. Chaque test continue le précédent. */
test.describe.configure({ mode: 'serial' });

const camille = personne('Camille', '0601020304');
const alex = personne('Alex', '0605060708');
const entreprise = `Plomberie ${Date.now()}`;
const titreDemande = `Fuite sous l’évier ${Date.now()}`;
const RUE = '12 rue des Essais';
// Suffixe en base 36 : une suite de chiffres passerait pour un numéro de téléphone.
const MESSAGE = `Je passe jeudi matin ${Date.now().toString(36)}`;
const COMMENTAIRE = `Travail soigné ${Date.now().toString(36)}`;

let client: Page;
let artisan: Page;
let cheminDemande: string;
let cheminMission: string;

test.beforeAll(async ({ browser }) => {
  client = await nouveauVisiteur(browser);
  artisan = await nouveauVisiteur(browser);
});

const titre = (page: Page, name: string) => page.getByRole('heading', { level: 1, name });

/** Entrée du menu : le lien de retour d'une page de détail porte le même nom. */
const menu = (page: Page, name: string) =>
  page
    .getByRole('navigation', { name: 'Navigation principale' })
    .getByRole('link', { name, exact: true })
    .click();

/** Dernière partie d'une page de détail, repliée au départ. */
const ouvrirHistorique = (page: Page) => page.getByRole('heading', { name: 'Historique' }).click();

async function confirmer(page: Page, bouton: string) {
  const fenetre = page.getByRole('dialog');
  await expect(fenetre).toBeVisible();
  await verifierAccessibilite(page);
  await fenetre.getByRole('button', { name: bouton }).click();
}

test('un client et un artisan s’inscrivent', async () => {
  await inscrire(client, camille, 'client');
  await expect(titre(client, `Bonjour ${camille.prenom}`)).toBeVisible();
  await verifierAccessibilite(client);
  await inscrire(artisan, alex, 'artisan');
  await expect(artisan.getByText(/une fois votre profil complété et vérifié/)).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('aucun jeton n’est lisible par les scripts', async () => {
  const visible = await client.evaluate(() => ({
    cookies: document.cookie,
    stockage: window.localStorage.length + window.sessionStorage.length,
  }));
  expect(visible).toEqual({ cookies: '', stockage: 0 });
  const [cookie] = await client.context().cookies();
  expect(cookie).toMatchObject({ httpOnly: true, sameSite: 'Strict' });
});

test('l’artisan complète son profil', async () => {
  await artisan.getByRole('link', { name: 'Voir mon profil' }).click();
  await expect(titre(artisan, 'Mon profil')).toBeVisible();
  await verifierAccessibilite(artisan);
  await artisan.getByLabel('Nom affiché aux clients').fill(entreprise);
  await artisan.getByLabel('Numéro SIRET').fill(siret());
  await artisan.getByLabel('Ville d’intervention').fill('Lyon');
  await artisan.getByRole('button', { name: 'Enregistrer mon profil' }).click();
  await expect(artisan.getByText('Votre profil est en cours de vérification')).toBeVisible();

  await artisan.getByLabel('Métier').selectOption({ index: 1 });
  await artisan.getByLabel('Tarif horaire indicatif').fill('45');
  await artisan.getByLabel('Années d’expérience').fill('8');
  await artisan.getByRole('button', { name: 'Ajouter ce métier' }).click();
  await expect(artisan.getByText('8 ans d’expérience')).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('l’artisan envoie un document de vérification privé', async () => {
  await artisan.getByLabel('Document').setInputFiles(KBIS);
  await artisan.getByRole('button', { name: 'Envoyer le document' }).click();
  await expect(artisan.getByText('Document envoyé.')).toBeVisible();
  await expect(artisan.getByRole('button', { name: 'Retirer kbis.pdf' })).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('l’administrateur lit le document puis approuve l’artisan', async ({ browser }) => {
  const admin = await nouveauVisiteur(browser);
  const { email, motDePasse } = administrateur();
  await connecter(admin, email, motDePasse);
  await expect(titre(admin, 'Artisans à vérifier')).toBeVisible();
  const fiche = admin.getByRole('link', { name: entreprise });
  const suivante = admin.getByRole('link', { name: 'Page suivante' });
  await expect(admin.getByText('Chargement en cours…')).toHaveCount(0);
  while ((await fiche.count()) === 0) await suivante.click();
  await verifierAccessibilite(admin);
  await fiche.click();
  await expect(titre(admin, entreprise)).toBeVisible();
  await expect(admin.getByText('Non contrôlé : l’annuaire ne répondait pas').first()).toBeVisible();
  await verifierAccessibilite(admin);
  const telechargement = admin.waitForEvent('download');
  await admin.getByRole('link', { name: 'Télécharger kbis.pdf' }).click();
  expect((await telechargement).suggestedFilename()).toBe('kbis.pdf');
  const approuver = admin.getByRole('button', { name: `Approuver ${entreprise}` });
  await approuver.click();
  await confirmer(admin, 'Approuver');
  await expect(admin.getByText(`${entreprise} est approuvé.`)).toBeVisible();
  await ouvrirHistorique(admin);
  await expect(admin.getByText('Artisan approuvé')).toBeVisible();
  await admin.context().close();
});

test('le profil vérifié ne demande plus de document', async () => {
  await artisan.reload();
  await expect(
    artisan.getByText('Artisan vérifié : entreprise déclarée et en activité.'),
  ).toBeVisible();
  await expect(artisan.getByText('Documents de vérification')).toHaveCount(0);
});

test('l’artisan choisit les moyens de paiement qu’il accepte', async () => {
  await expect(artisan.getByRole('link', { name: 'Mes paiements' })).toHaveCount(0);
  await artisan.getByRole('button', { name: /^Modifier.*Comment on me paie/ }).click();
  await artisan.getByLabel('Virement').check();
  await artisan.getByLabel('Chèque').check();
  await artisan.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await expect(artisan.getByText('Moyens de paiement enregistrés.')).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('le client publie une demande avec une photo', async () => {
  await client.goto('/demandes/nouvelle');
  await expect(titre(client, 'Nouvelle demande')).toBeVisible();
  const continuer = client.getByRole('button', { name: 'Continuer' });
  await continuer.click();
  await expect(client.getByRole('alert')).toBeFocused();
  await verifierAccessibilite(client);

  await client.getByLabel('Métier').selectOption({ index: 1 });
  await continuer.click();
  await client.getByLabel('Titre').fill(titreDemande);
  await client.getByLabel('Description').fill('L’eau coule depuis hier soir.');
  await client.getByLabel('Photos').setInputFiles(PHOTO);
  await continuer.click();
  await client.getByLabel('Budget, en euros').fill('150,50');
  await client.getByLabel('Date souhaitée').fill(dans(5));
  await client.getByLabel('Numéro et rue').fill(RUE);
  await client.getByLabel('Code postal').fill('69001');
  await client.getByLabel('Ville').fill('Lyon');
  await client.getByRole('button', { name: 'Publier la demande' }).click();

  await expect(client.getByText('Votre demande est publiée.')).toBeVisible();
  await expect(titre(client, titreDemande)).toBeVisible();
  await photoAffichee(client);
  await verifierAccessibilite(client);
  cheminDemande = new URL(client.url()).pathname;
});

async function photoAffichee(page: Page) {
  const photo = page.getByRole('img', { name: 'Photo 1 de la demande' });
  await photo.scrollIntoViewIfNeeded();
  await expect
    .poll(() => photo.evaluate((image) => (image as HTMLImageElement).naturalWidth))
    .toBeGreaterThan(0);
}

test('l’artisan propose une offre sans voir l’adresse ni le nom du client', async () => {
  await menu(artisan, 'Demandes');
  await artisan.getByRole('link', { name: titreDemande }).click();
  await expect(titre(artisan, titreDemande)).toBeVisible();
  await expect(artisan.getByText('69001 Lyon')).toBeVisible();
  await photoAffichee(artisan);
  const contenu = await artisan.locator('main').innerText();
  for (const secret of [RUE, camille.prenom, camille.telephone]) {
    expect(contenu).not.toContain(secret);
  }
  await verifierAccessibilite(artisan);

  await artisan.getByRole('button', { name: 'Proposer une offre' }).click();
  await verifierAccessibilite(artisan);
  await artisan.getByLabel('Prix, en euros').fill('120');
  await artisan.getByLabel('Durée estimée').fill('2,5');
  await artisan.getByLabel(/Message au client/).fill('Déplacement et joint compris.');
  await artisan.getByRole('button', { name: 'Envoyer l’offre' }).click();
  await expect(artisan.getByText('Votre offre est envoyée.')).toBeVisible();
  await expect(titre(artisan, titreDemande)).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('une seconde offre sur la même demande est refusée clairement', async () => {
  await artisan.getByRole('link', { name: 'Voir la demande' }).click();
  await artisan.getByRole('button', { name: 'Proposer une offre' }).click();
  await artisan.getByLabel('Prix, en euros').fill('110');
  await artisan.getByLabel('Durée estimée').fill('2');
  await artisan.getByRole('button', { name: 'Envoyer l’offre' }).click();
  const alerte = artisan.getByRole('alert');
  await expect(alerte).toContainText('Vous avez déjà fait une offre sur cette demande.');
  await artisan.getByRole('dialog').getByRole('button', { name: 'Retour' }).click();
  await expect(artisan.getByRole('dialog')).toBeHidden();
});

test('le client accepte l’offre après confirmation', async () => {
  await client.goto('/');
  await verifierAccessibilite(client);
  await client.getByRole('link', { name: 'Comparer et choisir' }).click();
  await expect(client.getByRole('button', { name: `Choisir ${entreprise}` })).toBeVisible();
  await verifierAccessibilite(client);
  await client.getByRole('link', { name: entreprise }).click();
  await expect(titre(client, `Offre de ${entreprise}`)).toBeVisible();
  await expect(client.getByText('Virement, Chèque')).toBeVisible();
  await expect(
    client.getByText('Vous payez directement l’artisan. Demandez-lui une facture.'),
  ).toBeVisible();
  await verifierAccessibilite(client);
  const accepter = client.getByRole('button', { name: `Choisir ${entreprise}` });
  await accepter.click();
  await client.keyboard.press('Escape');
  await expect(client.getByRole('dialog')).toBeHidden();
  await expect(accepter).toBeFocused();

  await accepter.click();
  await confirmer(client, `Choisir ${entreprise}`);
  await expect(client.getByText('Offre acceptée. La mission est créée.')).toBeVisible();
  cheminMission = new URL(client.url()).pathname;
});

test('la mission et les coordonnées sont visibles des deux côtés', async () => {
  await expect(client.getByText(`Pour « ${titreDemande} »`)).toBeVisible();
  await expect(client.getByText(entreprise).first()).toBeVisible();
  await expect(client.getByRole('link', { name: `Appeler ${entreprise}` })).toHaveAttribute(
    'href',
    `tel:${alex.telephone}`,
  );
  await verifierAccessibilite(client);
  await menu(client, 'Mes missions');
  await expect(client.getByText('Date d’intervention à fixer.')).toBeVisible();
  await verifierAccessibilite(client);

  await menu(artisan, 'Mes missions');
  await verifierAccessibilite(artisan);
  await artisan.getByRole('link', { name: /Mission n°/ }).click();
  await expect(artisan.getByText(`Pour « ${titreDemande} »`)).toBeVisible();
  await expect(artisan.getByText(RUE)).toBeVisible();
  await expect(artisan.getByText('69001 Lyon')).toBeVisible();
  await expect(artisan.getByText(camille.prenom).first()).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('client et artisan échangent des messages, jamais des coordonnées', async () => {
  const champ = artisan.getByLabel(/^Écrire à /);
  await champ.fill(MESSAGE);
  await artisan.getByRole('button', { name: 'Envoyer' }).click();
  await expect(artisan.getByText(MESSAGE)).toBeVisible();
  await expect(champ).toHaveValue('');
  await champ.fill('Appelez-moi au 06 11 22 33 44');
  await artisan.getByRole('button', { name: 'Envoyer' }).click();
  await expect(
    artisan.getByRole('alert').filter({ hasText: /N’écrivez ni téléphone/ }),
  ).toBeVisible();
  await verifierAccessibilite(artisan);

  await client.reload();
  await client.getByRole('link', { name: /Notifications\s*\(\d+ non lue/ }).click();
  await expect(titre(client, 'Notifications')).toBeVisible();
  await verifierAccessibilite(client);
  await client
    .getByRole('link', { name: `${entreprise} vous a écrit` })
    .first()
    .click();
  await expect(client.getByText(MESSAGE)).toBeVisible();
  await client
    .getByRole('button', { name: /^Actions sur le message du/ })
    .first()
    .click();
  await client.getByRole('menuitem', { name: 'Signaler' }).click();
  await confirmer(client, 'Signaler');
  await expect(client.getByText('Message signalé à notre équipe.')).toBeVisible();
});

test('un autre client ne voit ni la demande ni la mission', async ({ browser }) => {
  const intrus = await nouveauVisiteur(browser);
  await inscrire(intrus, personne('Dominique', '0609101112'), 'client');
  for (const chemin of [cheminDemande, cheminMission]) {
    const reponse = intrus.waitForResponse((recue) => recue.url().includes(`moi${chemin}`));
    await intrus.goto(chemin);
    expect((await reponse).status()).toBe(404);
    await expect(intrus.getByText(/n’existe pas ou n’est pas accessible/)).toBeVisible();
    await expect(intrus.getByText(titreDemande)).toHaveCount(0);
  }
  await intrus.goto('/admin/artisans');
  await expect(titre(intrus, 'Page introuvable')).toBeVisible();
  await intrus.context().close();
});

test('la mission ne demande aucun paiement en ligne', async () => {
  await client.goto(cheminMission);
  await expect(client.getByText('Virement, Chèque')).toBeVisible();
  await expect(client.getByRole('button', { name: /^Payer / })).toHaveCount(0);
  await verifierAccessibilite(client);
});

test('l’artisan mène la mission à son terme', async () => {
  await artisan.getByRole('button', { name: 'Fixer la date' }).click();
  await artisan.getByLabel('Date et heure de l’intervention').fill(`${dans(3)}T09:30`);
  await confirmer(artisan, 'Enregistrer la date');
  await expect(artisan.getByText('La date est enregistrée.')).toBeVisible();
  await artisan.getByRole('button', { name: 'Commencer l’intervention' }).click();
  await expect(artisan.getByText('L’intervention est commencée.')).toBeVisible();
  await artisan.getByRole('button', { name: 'Terminer l’intervention' }).click();
  await confirmer(artisan, 'Terminer l’intervention');
  await expect(artisan.getByText('L’intervention est terminée.')).toBeVisible();
  await expect(artisan.getByText(`${RUE}, 69001 Lyon`)).toHaveCount(0);
  await verifierAccessibilite(artisan);

  await client.goto(cheminMission);
  await expect(titre(client, 'Travaux terminés')).toBeVisible();
});

test('le client déclare avoir payé, l’artisan déclare le paiement reçu', async () => {
  await client.getByRole('button', { name: 'J’ai payé' }).click();
  await expect(client.getByText('C’est noté : vous avez payé.')).toBeVisible();
  await verifierAccessibilite(client);

  await artisan.reload();
  await expect(artisan.getByText('Le client indique avoir payé.')).toBeVisible();
  await artisan.getByRole('button', { name: 'Paiement reçu' }).click();
  await expect(artisan.getByText('C’est noté : paiement reçu.')).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('le client note l’artisan une seule fois et l’artisan lit l’avis', async () => {
  await expect(
    client.getByText('La mission est finie : vous pouvez relire les messages, plus en écrire.'),
  ).toBeVisible();
  await client.getByRole('link', { name: 'Donner mon avis' }).click();
  await client.getByLabel('Note').selectOption('5');
  await client.getByLabel(/Commentaire/).fill(COMMENTAIRE);
  await client.getByRole('button', { name: 'Publier mon avis' }).click();
  await expect(client.getByText('Vous avez donné 5 sur 5.')).toBeVisible();
  await expect(client.getByRole('button', { name: 'Publier mon avis' })).toHaveCount(0);
  await verifierAccessibilite(client);

  await artisan.goto('/artisan/profil');
  await expect(artisan.getByText(COMMENTAIRE)).toBeVisible();
  await expect(artisan.getByText(camille.prenom)).toHaveCount(0);
  await verifierAccessibilite(artisan);
});

test('l’administrateur masque le message signalé puis l’avis', async ({ browser }) => {
  const admin = await nouveauVisiteur(browser);
  const { email, motDePasse } = administrateur();
  await connecter(admin, email, motDePasse);
  await admin.getByRole('link', { name: 'Demandes', exact: true }).click();
  await admin.getByRole('link', { name: 'Messages signalés' }).click();
  const signale = admin.getByRole('listitem').filter({ hasText: MESSAGE });
  await verifierAccessibilite(admin);
  await signale.getByRole('button', { name: /Masquer le message/ }).click();
  await confirmer(admin, 'Masquer');
  await expect(admin.getByText('Le message est masqué.')).toBeVisible();

  await admin.getByRole('link', { name: 'Avis', exact: true }).click();
  const avis = admin.getByRole('listitem').filter({ hasText: COMMENTAIRE });
  await verifierAccessibilite(admin);
  await avis.getByRole('button', { name: /Masquer l’avis/ }).click();
  await confirmer(admin, 'Masquer');
  await expect(avis.getByText('Masqué : hors de la note de l’artisan.')).toBeVisible();
  await admin.context().close();
});

test('après la déconnexion, le retour arrière ne montre plus rien', async () => {
  await client.goto(cheminDemande);
  await expect(titre(client, titreDemande)).toBeVisible();
  const [cookie] = await client.context().cookies();
  await choisirDansLeMenuDuCompte(client, 'Se déconnecter');
  await expect(client.getByRole('link', { name: 'Se connecter' })).toBeVisible();
  await client.goBack();
  await expect(titre(client, 'Se connecter')).toBeVisible();
  await expect(client.getByText(titreDemande)).toHaveCount(0);

  // L'ancien cookie, s'il avait été copié, ne vaut plus rien non plus.
  if (!cookie) throw new Error('La session devait avoir un cookie');
  await client.context().addCookies([cookie]);
  await client.goto(cheminDemande);
  await expect(titre(client, 'Se connecter')).toBeVisible();
});
