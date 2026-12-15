import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import {
  KBIS,
  PHOTO,
  administrateur,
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

/** Entrée du menu : le fil d'Ariane peut porter le même nom. */
const menu = (page: Page, name: string) =>
  page
    .getByRole('navigation', { name: 'Navigation principale' })
    .getByRole('link', { name, exact: true })
    .click();

/** Sections d'une page de détail : une seule est affichée sur un grand écran. */
const section = (page: Page, name: string) =>
  page.getByRole('navigation', { name: 'Sections de la page' }).getByRole('link', { name }).click();

async function confirmer(page: Page, bouton: string) {
  const fenetre = page.getByRole('dialog');
  await expect(fenetre).toBeVisible();
  await verifierAccessibilite(page);
  await fenetre.getByRole('button', { name: bouton }).click();
}

test('un client et un artisan s’inscrivent', async () => {
  await inscrire(client, camille, 'client');
  await expect(titre(client, 'Mes demandes')).toBeVisible();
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
  await expect(titre(admin, `Vérification : ${entreprise}`)).toBeVisible();
  await expect(admin.getByText('Non contrôlé : l’annuaire ne répondait pas').first()).toBeVisible();
  await section(admin, 'Documents');
  await verifierAccessibilite(admin);
  const telechargement = admin.waitForEvent('download');
  await admin.getByRole('link', { name: 'Télécharger kbis.pdf' }).click();
  expect((await telechargement).suggestedFilename()).toBe('kbis.pdf');
  const approuver = admin.getByRole('button', { name: `Approuver ${entreprise}` });
  await approuver.click();
  await confirmer(admin, 'Approuver');
  await expect(admin.getByText(`${entreprise} est approuvé.`)).toBeVisible();
  await section(admin, 'Historique');
  await expect(admin.getByText('Artisan approuvé')).toBeVisible();
  await admin.context().close();
});

test('le profil vérifié ne demande plus de document', async () => {
  await artisan.reload();
  await expect(artisan.getByText('Votre profil est vérifié.')).toBeVisible();
  await expect(artisan.getByText('Documents de vérification')).toHaveCount(0);
});

test('l’artisan active son compte de versement (prestataire simulé en dev)', async () => {
  await menu(artisan, 'Versements');
  await expect(titre(artisan, 'Mes versements')).toBeVisible();
  await expect(artisan.getByText(/pas encore de compte de versement/)).toBeVisible();
  await verifierAccessibilite(artisan);
  await artisan.getByRole('button', { name: 'Recevoir mes paiements' }).click();
  await artisan.waitForURL(/retour=1/);
  await expect(artisan.getByText(/Votre compte est actif/)).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('le client publie une demande avec une photo', async () => {
  await client.getByRole('banner').getByRole('link', { name: 'Déposer une demande' }).click();
  await expect(titre(client, 'Nouvelle demande')).toBeVisible();
  await client.getByRole('button', { name: 'Publier la demande' }).click();
  await expect(client.getByRole('alert')).toBeFocused();
  await verifierAccessibilite(client);

  await client.getByLabel('Titre').fill(titreDemande);
  await client.getByLabel('Métier').selectOption({ index: 1 });
  await client.getByLabel('Description').fill('L’eau coule depuis hier soir.');
  await client.getByLabel('Budget minimum').fill('80');
  await client.getByLabel('Budget maximum').fill('150,50');
  await client.getByLabel('Date souhaitée').fill(dans(5));
  await client.getByLabel('Numéro et rue').fill(RUE);
  await client.getByLabel('Code postal').fill('69001');
  await client.getByLabel('Ville').fill('Lyon');
  await client.getByLabel('Photos').setInputFiles(PHOTO);
  await client.getByRole('button', { name: 'Publier la demande' }).click();

  await expect(client.getByText('Votre demande est publiée.')).toBeVisible();
  await expect(titre(client, `Demande : ${titreDemande}`)).toBeVisible();
  await section(client, 'Photos');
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
  await menu(artisan, 'Demandes disponibles');
  await artisan.getByRole('link', { name: titreDemande }).click();
  await expect(titre(artisan, `Demande : ${titreDemande}`)).toBeVisible();
  await expect(artisan.getByText('69001 Lyon')).toBeVisible();
  await section(artisan, 'Photos');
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
  await expect(titre(artisan, `Offre : ${titreDemande}`)).toBeVisible();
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
  await client.reload();
  await client.getByRole('link', { name: 'Voir les offres reçues' }).click();
  await verifierAccessibilite(client);
  await client.getByRole('link', { name: `Offre de ${entreprise}` }).click();
  await expect(titre(client, `Offre de ${entreprise}`)).toBeVisible();
  await verifierAccessibilite(client);
  const accepter = client.getByRole('button', { name: `Accepter l’offre de ${entreprise}` });
  await accepter.click();
  await client.keyboard.press('Escape');
  await expect(client.getByRole('dialog')).toBeHidden();
  await expect(accepter).toBeFocused();

  await accepter.click();
  await confirmer(client, 'Accepter');
  await expect(client.getByText('Offre acceptée. La mission est créée.')).toBeVisible();
  cheminMission = new URL(client.url()).pathname;
});

test('la mission et les coordonnées sont visibles des deux côtés', async () => {
  await expect(titre(client, `Mission : ${titreDemande}`)).toBeVisible();
  await expect(client.getByText(entreprise).first()).toBeVisible();
  await expect(client.getByText(alex.telephone)).toBeVisible();
  await verifierAccessibilite(client);
  await menu(client, 'Mes missions');
  await expect(client.getByText('Date d’intervention à fixer.')).toBeVisible();
  await verifierAccessibilite(client);

  await menu(artisan, 'Mes missions');
  await verifierAccessibilite(artisan);
  await artisan.getByRole('link', { name: /Mission n°/ }).click();
  await expect(titre(artisan, `Mission : ${titreDemande}`)).toBeVisible();
  await expect(artisan.getByText(`${RUE}, 69001 Lyon`)).toBeVisible();
  await expect(artisan.getByText(camille.prenom).first()).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('client et artisan échangent des messages, jamais des coordonnées', async () => {
  await section(artisan, 'Messages');
  const champ = artisan.getByLabel('Votre message');
  await champ.fill(MESSAGE);
  await artisan.getByRole('button', { name: 'Envoyer' }).click();
  await expect(artisan.getByText(MESSAGE)).toBeVisible();
  await expect(champ).toHaveValue('');
  await champ.fill('Appelez-moi au 06 11 22 33 44');
  await artisan.getByRole('button', { name: 'Envoyer' }).click();
  await expect(artisan.getByRole('alert').filter({ hasText: /Pas de telephone/ })).toBeVisible();
  await verifierAccessibilite(artisan);

  await client.reload();
  await client.getByRole('link', { name: /Notifications\s*\(\d+ non lue/ }).click();
  await expect(titre(client, 'Notifications')).toBeVisible();
  await verifierAccessibilite(client);
  await client
    .getByRole('link', { name: /Nouveau message sur la mission/ })
    .first()
    .click();
  await expect(client.getByText(MESSAGE)).toBeVisible();
  await client.getByRole('button', { name: /Signaler le message du/ }).click();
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

test('le client paie la mission avant l’intervention (paiement simulé en dev)', async () => {
  await client.goto(cheminMission);
  await client.getByRole('button', { name: /^Payer / }).click();
  await expect(client.getByText('Paiement reçu. L’artisan peut commencer.')).toBeVisible();
  await section(client, 'Paiement');
  await expect(client.getByText('Payé', { exact: true })).toBeVisible();
  await verifierAccessibilite(client);

  await section(artisan, 'Paiement');
  await artisan.reload();
  await expect(artisan.getByText(/Le client a payé/)).toBeVisible();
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
  await expect(client.getByText('Terminée', { exact: true })).toBeVisible();
});

test('le client confirme la fin et l’artisan voit son versement, commission déduite', async () => {
  await client.getByRole('button', { name: 'Confirmer la fin et payer l’artisan' }).click();
  await confirmer(client, 'Confirmer la fin et payer l’artisan');
  await expect(client.getByText('Merci. L’argent revient maintenant à l’artisan.')).toBeVisible();
  await section(client, 'Paiement');
  await expect(client.getByText('L’argent a été versé à l’artisan.')).toBeVisible();
  await verifierAccessibilite(client);

  await menu(artisan, 'Versements');
  await artisan.getByRole('link', { name: 'Paiements des clients' }).click();
  await expect(titre(artisan, 'Paiements des clients')).toBeVisible();
  await expect(artisan.getByText('Fin confirmée', { exact: true })).toBeVisible();
  await verifierAccessibilite(artisan);

  await menu(artisan, 'Versements');
  await expect(artisan.getByText('Versé', { exact: true })).toBeVisible();
  await expect(artisan.getByText(/^108,00/)).toBeVisible();
  await artisan.getByRole('link', { name: /Mission n°/ }).click();
  await expect(titre(artisan, `Versement : ${titreDemande}`)).toBeVisible();
  await expect(artisan.getByText(/^12,00/)).toBeVisible();
  await verifierAccessibilite(artisan);
});

test('le client note l’artisan une seule fois et l’artisan lit l’avis', async () => {
  await section(client, 'Messages');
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
  await expect(titre(client, `Demande : ${titreDemande}`)).toBeVisible();
  const [cookie] = await client.context().cookies();
  await client.getByRole('button', { name: 'Se déconnecter' }).click();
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
