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
    expect(await screen.findByText(textes.monCompte.confirmee)).toBeTruthy();
    saisir(textes.monCompte.motDePasse, 'mon mot de passe');
    cliquer(textes.monCompte.supprimer);
    await waitFor(() => expect(routeur.state.location.pathname).toBe('/'));
    const suppression = appels.find((appel) => appel.chemin.endsWith('/suppression'));
    expect(suppression?.corps).toEqual({ motDePasse: 'mon mot de passe' });
    await waitFor(() => expect(screen.queryByRole('link', { name: 'Camille' })).toBeNull());
  });

  it('n’existe pas pour un administrateur', async () => {
    fauxServeur({ [SESSION]: connecte('ADMIN') });
    ouvrirSite('/compte');
    await titre(textes.commun.introuvableTitre);
  });
});

describe('pages légales', () => {
  it('sont ouvertes à tous, liées en pied de page et marquées comme modèles', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/mentions-legales');
    await titre(textes.legal.mentions);
    expect(screen.getByText(textes.legal.modele)).toBeTruthy();
    fireEvent.click(screen.getByRole('link', { name: textes.legal.lienConfidentialite }));
    await titre(textes.legal.confidentialite);
    fireEvent.click(screen.getByRole('link', { name: textes.legal.lienCgu }));
    await titre(textes.legal.cgu);
    expect(screen.getByText(textes.legal.modele)).toBeTruthy();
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
