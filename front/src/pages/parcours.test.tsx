import { cleanup, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { ARTISAN_ADMIN } from '../composants/prochaineEtape';
import { fauxServeur, pageDe, refus, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const SESSION = 'GET /api/auth/session';
const visiteur: [number, unknown] = [401, refus('Authentification requise')];
const connecte = (role: 'CLIENT' | 'ARTISAN' | 'ADMIN'): [number, unknown] => [
  200,
  { utilisateur: utilisateur(role) },
];
const DEMANDES = 'GET /api/clients/moi/demandes?page=0';
const date = '2030-06-15T10:00:00Z';

const saisir = (etiquette: RegExp | string, value: string) =>
  fireEvent.change(screen.getByLabelText(etiquette), { target: { value } });
const cliquer = (name: string) => fireEvent.click(screen.getByRole('button', { name }));
const titre = (name: string) => screen.findByRole('heading', { level: 1, name });

beforeEach(oublierJetonCsrf);
afterEach(cleanup);

describe('accès aux pages', () => {
  it('envoie un visiteur à la connexion, puis le ramène où il allait', async () => {
    fauxServeur({
      [SESSION]: visiteur,
      'POST /api/auth/connexion': connecte('CLIENT'),
      'GET /api/clients/moi/missions?page=0': [200, pageDe()],
    });
    const routeur = ouvrirSite('/missions');
    await titre(textes.connexion.titre);
    expect(screen.getByText(textes.erreurs.sessionExpiree)).toBeTruthy();
    saisir(textes.connexion.email, 'camille@exemple.fr');
    saisir(textes.connexion.motDePasse, 'un mot de passe solide');
    cliquer(textes.connexion.envoyer);
    await titre(textes.missions.titre);
    expect(routeur.state.location.pathname).toBe('/missions');
  });

  it('cache à un client les pages d’un autre rôle', async () => {
    fauxServeur({ [SESSION]: connecte('CLIENT') });
    ouvrirSite('/admin/artisans');
    await titre(textes.commun.introuvableTitre);
  });

  it('revient à la connexion quand la session expire', async () => {
    fauxServeur({ [SESSION]: connecte('CLIENT'), [DEMANDES]: visiteur });
    ouvrirSite('/demandes');
    await titre(textes.connexion.titre);
  });

  it('quitte la page privée et oublie tout à la déconnexion', async () => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [DEMANDES]: [200, pageDe()],
      'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
      'POST /api/auth/deconnexion': [204],
    });
    const routeur = ouvrirSite('/demandes');
    await screen.findByText(textes.demandes.vide);
    fireEvent.click(screen.getByRole('button', { name: /^Menu de / }));
    fireEvent.click(screen.getByRole('menuitem', { name: textes.navigation.deconnexion }));
    await titre(textes.accueil.titre);
    await screen.findByRole('link', { name: textes.navigation.connexion });
    await routeur.navigate('/demandes');
    await titre(textes.connexion.titre);
  });
});

describe('états d’un écran', () => {
  it('affiche le chargement, puis l’erreur, puis la liste après un nouvel essai', async () => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [DEMANDES]: [
        [400, refus('Panne étrange')],
        [200, pageDe()],
      ],
    });
    ouvrirSite('/demandes');
    expect(screen.getByText(textes.commun.chargement)).toBeTruthy();
    expect(await screen.findByText('Panne étrange')).toBeTruthy();
    cliquer(textes.commun.reessayer);
    expect(await screen.findByText(textes.demandes.vide)).toBeTruthy();
  });

  it('dit à un artisan non vérifié ce qu’il doit faire', async () => {
    fauxServeur({
      [SESSION]: connecte('ARTISAN'),
      'GET /api/artisans/moi/demandes?page=0': [403, refus('Profil artisan non verifie')],
    });
    ouvrirSite('/artisan/demandes');
    expect(await screen.findByText(textes.artisan.nonVerifie)).toBeTruthy();
    const lien = screen.getByRole('link', { name: textes.artisan.voirProfil });
    expect(lien.getAttribute('href')).toBe('/artisan/profil');
  });
});

describe('formulaires', () => {
  it('montre l’erreur près du champ et dans le résumé, qui prend le focus', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/inscription');
    await titre(textes.inscription.titre);
    saisir(textes.inscription.email, 'camille');
    cliquer(textes.inscription.envoyer);
    const resume = await screen.findByRole('alert');
    expect(document.activeElement).toBe(resume);
    const champ = screen.getByLabelText(textes.inscription.email);
    expect(champ.getAttribute('aria-invalid')).toBe('true');
    expect(champ.getAttribute('aria-describedby')).toBe('email-erreur');
    fireEvent.click(within(resume).getByRole('link', { name: /nom@exemple\.fr/ }));
    expect(document.activeElement).toBe(champ);
  });

  it('le téléphone est obligatoire pour un artisan, facultatif pour un client', async () => {
    fauxServeur({ [SESSION]: visiteur });
    ouvrirSite('/inscription?role=artisan');
    await titre(textes.inscription.titre);
    cliquer(textes.inscription.envoyer);
    const telephone = await screen.findByLabelText(/^Téléphone/);
    expect(telephone.getAttribute('aria-invalid')).toBe('true');
    expect(screen.getAllByText(textes.erreurs.telephoneArtisan).length).toBeGreaterThan(0);
    fireEvent.click(screen.getByRole('radio', { name: new RegExp(textes.inscription.client) }));
    cliquer(textes.inscription.envoyer);
    await waitFor(() => expect(screen.queryByText(textes.erreurs.telephoneArtisan)).toBeNull());
    expect(screen.getByLabelText(/^Téléphone/).getAttribute('aria-invalid')).not.toBe('true');
  });

  it('range l’erreur du serveur sous son champ', async () => {
    const champs = [{ field: 'email', message: "L'email n'est pas valide" }];
    fauxServeur({
      [SESSION]: visiteur,
      'POST /api/auth/inscription': [400, refus('Erreur', champs)],
    });
    ouvrirSite('/inscription');
    await titre(textes.inscription.titre);
    saisir(textes.inscription.prenom, 'Camille');
    saisir(textes.inscription.nom, 'Martin');
    saisir(textes.inscription.email, 'camille@exemple.fr');
    saisir(textes.inscription.motDePasse, 'un mot de passe solide');
    cliquer(textes.inscription.envoyer);
    const champ = screen.getByLabelText(textes.inscription.email);
    await waitFor(() => expect(champ.getAttribute('aria-invalid')).toBe('true'));
  });
});

it('explique un conflit en haut de la page et relit la page', async () => {
  const artisan = {
    id: 9,
    utilisateurId: 4,
    nomAffichage: 'Plomberie Haute',
    numeroSiret: '73282932000074',
    villeIntervention: 'Lyon',
    description: null,
    statutVerification: 'EN_ATTENTE',
    resultatAnnuaire: 'ACTIF',
    creeLe: date,
  };
  fauxServeur({
    [SESSION]: connecte('ADMIN'),
    'GET /api/admin/artisans/9/documents': [200, []],
    'GET /api/admin/audit?cible=PROFIL_ARTISAN&cibleId=9&page=0': [200, pageDe()],
    'GET /api/admin/artisans/9': [
      [200, artisan],
      [200, { ...artisan, statutVerification: 'VERIFIE' }],
    ],
    'GET /api/csrf': [200, { jetonCsrf: 'abc' }],
    'PUT /api/admin/artisans/9/verification': [409, refus('modifie')],
  });
  const { approuverNom, approuver } = textes.admin;
  ouvrirSite('/admin/artisans/9');
  await titre(artisan.nomAffichage);
  cliquer(approuverNom(artisan.nomAffichage));
  cliquer(approuver);
  expect(await screen.findByText(textes.erreurs.conflit)).toBeTruthy();
  expect(await screen.findByText(ARTISAN_ADMIN.VERIFIE.explication)).toBeTruthy();
});

describe('filtre des listes de la personne', () => {
  const filtree = 'GET /api/clients/moi/demandes?statut=ANNULEE&page=0';

  it('sans résultat, propose de tout afficher', async () => {
    fauxServeur({
      [SESSION]: connecte('CLIENT'),
      [DEMANDES]: [200, { ...pageDe(), total: 0 }],
      [filtree]: [200, pageDe()],
    });
    ouvrirSite('/demandes?statut=ANNULEE');
    expect(await screen.findByText(textes.listes.sansResultat)).toBeTruthy();
    expect(screen.getByLabelText<HTMLSelectElement>(textes.admin.statut).value).toBe('ANNULEE');
    fireEvent.click(screen.getByRole('link', { name: textes.listes.effacer }));
    expect(await screen.findByText(textes.demandes.vide)).toBeTruthy();
    expect(screen.queryByLabelText(textes.admin.statut)).toBeNull();
  });
});
