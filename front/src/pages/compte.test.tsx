import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, refus, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { EDITEUR } from '../config/editeur';
import { textes } from '../textes';

const SESSION = 'GET /api/auth/session';
const CSRF = 'GET /api/csrf';
const JETON = 'AbCdEfGhIjKlMnOpQrStUv_-12';
const visiteur: [number, unknown] = [401, refus('Authentification requise')];
const connecte = (role: 'CLIENT' | 'ARTISAN' | 'ADMIN'): [number, unknown] => [
  200,
  { utilisateur: utilisateur(role) },
];
const profil = (emailConfirme: boolean): [number, unknown] => [
  200,
  { ...utilisateur('CLIENT'), emailConfirme },
];

const saisir = (etiquette: string, value: string) =>
  fireEvent.change(screen.getByLabelText(etiquette), { target: { value } });
const cliquer = (name: string) => fireEvent.click(screen.getByRole('button', { name }));
const titre = (name: string) => screen.findByRole('heading', { level: 1, name });

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

describe('mot de passe oublié', () => {
  it('donne le même message sans dire si le compte existe', async () => {
    const appels = fauxServeur({
      [SESSION]: visiteur,
      'POST /api/auth/mot-de-passe-oublie': [202],
    });
    ouvrirSite('/connexion');
    fireEvent.click(await screen.findByRole('link', { name: textes.connexion.oublie }));
    await titre(textes.oubli.titre);
    saisir(textes.oubli.email, 'camille@exemple.fr');
    cliquer(textes.oubli.envoyer);
    expect(await screen.findByText(textes.oubli.envoye)).toBeTruthy();
    expect(appels.at(-1)?.corps).toEqual({ email: 'camille@exemple.fr' });
  });

  it('envoie le jeton du lien avec le nouveau mot de passe, puis mène à la connexion', async () => {
    const appels = fauxServeur({ [SESSION]: visiteur, 'POST /api/auth/reinitialisation': [204] });
    const routeur = ouvrirSite(`/reinitialisation#jeton=${JETON}`);
    await titre(textes.reinitialisation.titre);
    saisir(textes.reinitialisation.motDePasse, 'un nouveau mot de passe');
    cliquer(textes.reinitialisation.envoyer);
    await titre(textes.connexion.titre);
    expect(routeur.state.location.pathname).toBe('/connexion');
    expect(screen.getByText(textes.reinitialisation.fait)).toBeTruthy();
    expect(appels.at(-1)?.corps).toEqual({ jeton: JETON, motDePasse: 'un nouveau mot de passe' });
  });

  it('refuse un lien sans jeton valable sans rien envoyer', async () => {
    const appels = fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/reinitialisation#jeton=<script>');
    expect(await screen.findByText(textes.reinitialisation.lienAbsent)).toBeTruthy();
    expect(appels.filter((appel) => appel.methode === 'POST')).toHaveLength(0);
  });
});

describe('confirmation de l’adresse', () => {
  it('confirme au clic et montre le refus d’un lien expiré', async () => {
    fauxServeur({
      [SESSION]: visiteur,
      'POST /api/auth/confirmation-email': [[400, refus('Ce lien n’est plus valable')], [204]],
    });
    ouvrirSite(`/confirmation-email#jeton=${JETON}`);
    await titre(textes.confirmation.titre);
    cliquer(textes.confirmation.envoyer);
    expect(await screen.findByRole('alert')).toBeTruthy();
    cliquer(textes.confirmation.envoyer);
    expect(await screen.findByText(textes.confirmation.fait)).toBeTruthy();
  });
});

describe('mon compte', () => {
  it('renvoie le lien de confirmation et propose l’export', async () => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      'GET /api/utilisateurs/moi': profil(false),
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/utilisateurs/moi/confirmation-email': [202],
    });
    ouvrirSite('/compte');
    expect(await screen.findByText(textes.monCompte.nonConfirmee)).toBeTruthy();
    cliquer(textes.monCompte.renvoyer);
    expect(await screen.findByText(textes.monCompte.renvoye)).toBeTruthy();
    const lien = screen.getByRole('link', { name: textes.monCompte.exporter });
    expect(lien.getAttribute('href')).toBe('/api/utilisateurs/moi/export');
  });

  it('supprime le compte avec le mot de passe et revient à l’accueil en visiteur', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('ARTISAN'),
      'GET /api/utilisateurs/moi': profil(true),
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/utilisateurs/moi/suppression': [204],
    });
    const routeur = ouvrirSite('/compte');
    expect(await screen.findByText(textes.monCompte.informations)).toBeTruthy();
    saisir(textes.monCompte.motDePasse, 'mon mot de passe');
    cliquer(textes.monCompte.supprimer);
    await waitFor(() => expect(routeur.state.location.pathname).toBe('/'));
    const suppression = appels.find((appel) => appel.chemin.endsWith('/suppression'));
    expect(suppression?.corps).toEqual({ motDePasse: 'mon mot de passe' });
    await waitFor(() => expect(screen.queryByRole('link', { name: 'Camille' })).toBeNull());
  });

  it('« Modifier » n’ouvre que le champ de sa ligne', async () => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      'GET /api/utilisateurs/moi': profil(true),
      'GET /api/utilisateurs/moi/adresses': [200, []],
    });
    ouvrirSite('/compte');
    await screen.findByText(textes.monCompte.informations);
    const modifierEmail = await screen.findByRole('button', { name: /Modifier ?: E-mail/ });
    fireEvent.click(modifierEmail);
    expect(modifierEmail.getAttribute('aria-expanded')).toBe('true');
    expect(screen.getByLabelText(textes.monCompte.nouvelEmail)).toBeTruthy();
    expect(screen.queryByLabelText(textes.inscription.telephone, { exact: false })).toBeNull();
    expect(screen.queryByLabelText(textes.nouvelleDemande.rue)).toBeNull();
  });

  it('change l’e-mail avec le mot de passe et annonce le lien envoyé à la nouvelle adresse', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      'GET /api/utilisateurs/moi': profil(true),
      'GET /api/utilisateurs/moi/adresses': [200, []],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/utilisateurs/moi/email': [202],
    });
    ouvrirSite('/compte');
    fireEvent.click(await screen.findByRole('button', { name: /Modifier ?: E-mail/ }));
    saisir(textes.monCompte.nouvelEmail, 'nouvelle@exemple.fr');
    const ligne = screen.getByLabelText(textes.monCompte.nouvelEmail).closest('form');
    const motDePasse = ligne?.querySelector<HTMLInputElement>('input[name="motDePasse"]');
    fireEvent.change(motDePasse as HTMLInputElement, { target: { value: 'secret' } });
    cliquer(textes.monCompte.envoyerLien);
    expect(
      await screen.findByText(textes.monCompte.lienEnvoye('nouvelle@exemple.fr')),
    ).toBeTruthy();
    const envoi = appels.find((appel) => appel.chemin.endsWith('/moi/email'));
    expect(envoi?.corps).toEqual({ email: 'nouvelle@exemple.fr', motDePasse: 'secret' });
  });

  it('enregistre le téléphone en gardant l’adresse e-mail du compte', async () => {
    const appels = fauxServeur({
      [SESSION]: connecte('CLIENT'),
      'GET /api/utilisateurs/moi': profil(true),
      'GET /api/utilisateurs/moi/adresses': [200, []],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'PUT /api/utilisateurs/moi': [200, { ...utilisateur('CLIENT'), telephone: '0611223344' }],
    });
    ouvrirSite('/compte');
    fireEvent.click(await screen.findByRole('button', { name: /Modifier ?: Téléphone/ }));
    saisir(`${textes.inscription.telephone} ${textes.commun.facultatif}`, '0611223344');
    cliquer(textes.monCompte.valider);
    expect(await screen.findByText('0611223344')).toBeTruthy();
    const envoi = appels.find((appel) => appel.methode === 'PUT');
    expect(envoi?.corps).toMatchObject({
      email: utilisateur('CLIENT').email,
      telephone: '0611223344',
    });
  });

  it('change la photo, qui remplace aussitôt les initiales du menu', async () => {
    const photo = '/api/utilisateurs/moi/photo?v=abcd1234';
    const avec = { ...utilisateur('CLIENT'), photo };
    const appels = fauxServeur({
      [SESSION]: [connecte('CLIENT'), [200, { utilisateur: avec }]],
      'GET /api/utilisateurs/moi': profil(true),
      'GET /api/utilisateurs/moi/adresses': [200, []],
      [CSRF]: [200, { jetonCsrf: 'abc' }],
      'POST /api/utilisateurs/moi/photo': [200, avec],
    });
    ouvrirSite('/compte');
    const champ = await screen.findByLabelText(textes.monCompte.ajouterPhoto);
    const lourd = new File([new Uint8Array(5 * 1024 * 1024 + 1)], 'x.png', { type: 'image/png' });
    fireEvent.change(champ, { target: { files: [lourd] } });
    expect(await screen.findByText(textes.erreurs.photoTropGrosse)).toBeTruthy();
    expect(appels.some((appel) => appel.chemin.endsWith('/photo'))).toBe(false);
    const image = new File(['image'], 'moi.png', { type: 'image/png' });
    fireEvent.change(champ, { target: { files: [image] } });
    expect(await screen.findByText(textes.monCompte.photoEnregistree)).toBeTruthy();
    const menu = screen.getByRole('button', { name: textes.navigation.menuCompte('Camille') });
    await waitFor(() => expect(menu.querySelector('img')?.getAttribute('src')).toBe(photo));
  });

  it('n’existe pas pour un administrateur', async () => {
    fauxServeur({ [SESSION]: connecte('ADMIN') });
    ouvrirSite('/compte');
    await titre(textes.commun.introuvableTitre);
  });
});

describe('pages légales', () => {
  it('sont ouvertes à tous, liées en pied de page et sans information à remplir', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/mentions-legales');
    await titre(textes.legal.mentions);
    expect(document.body.textContent).not.toMatch(/À REMPLIR|à définir|MODÈLE/);
    fireEvent.click(screen.getByRole('link', { name: textes.legal.lienConfidentialite }));
    await titre(textes.legal.confidentialite);
    expect(document.body.textContent).not.toMatch(/À REMPLIR|à définir|MODÈLE/);
    fireEvent.click(screen.getByRole('link', { name: textes.legal.lienCgu }));
    await titre(textes.legal.cgu);
    expect(document.body.textContent).not.toMatch(/À REMPLIR|à définir|MODÈLE/);
  });

  it('donnent l’adresse de contact en lien e-mail, sur la page Contact et dans le pied de page', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/contact');
    await titre(textes.legal.contact);
    const liens = screen.getAllByRole('link', { name: EDITEUR.contact });
    expect(liens.map((lien) => lien.getAttribute('href'))).toEqual([
      'mailto:contact@coupdepro.com',
      'mailto:contact@coupdepro.com',
    ]);
  });

  it('disent que les données sont hébergées hors de l’Union européenne', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/confidentialite');
    await titre(textes.legal.confidentialite);
    expect(
      screen.getByRole('heading', { name: 'Hébergement hors de l’Union européenne' }),
    ).toBeTruthy();
  });
});
