import { cleanup, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { oublierJetonCsrf } from '../api/client';
import { fauxServeur, pageDe, utilisateur } from '../tests/serveur';
import { ouvrirSite } from '../tests/site';
import { textes } from '../textes';

const { versements: t, versementsAdmin: ta, paiement: tp, statuts } = textes;
const COMPTE = '/api/artisans/moi/compte-versement';
const VERSEMENTS = 'GET /api/artisans/moi/versements?page=0';
const date = '2030-06-15T10:00:00Z';

const communs = (role: 'CLIENT' | 'ARTISAN' | 'ADMIN') => ({
  'GET /api/auth/session': [200, { utilisateur: utilisateur(role) }] as [number, unknown],
  'GET /api/utilisateurs/moi/notifications/non-lues': [200, { nombre: 0 }] as [number, unknown],
  'GET /api/csrf': [200, { jetonCsrf: 'jeton' }] as [number, unknown],
});

const versement = (statut: string) => ({
  missionId: 4,
  montantBrutCentimes: 12000,
  commissionCentimes: 1200,
  montantNetCentimes: 10800,
  statut,
  creeLe: date,
  clotureLe: null,
});

const compte = (etat: string | null, enLigne = true): [number, unknown] => [
  200,
  { enLigne, etat, etatLe: etat && date },
];

beforeEach(oublierJetonCsrf);
afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('versements de l’artisan', () => {
  it('sans compte, demande un lien d’inscription au serveur', async () => {
    const appels = fauxServeur({
      ...communs('ARTISAN'),
      [`GET ${COMPTE}`]: compte(null),
      [VERSEMENTS]: [200, pageDe()],
      [`POST ${COMPTE}`]: [201, { url: '#inscription' }],
    });
    ouvrirSite('/artisan/versements');
    expect(await screen.findByText(t.sansCompte)).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: t.activer }));
    await waitFor(() =>
      expect(appels.some((a) => a.methode === 'POST' && a.chemin === COMPTE)).toBe(true),
    );
  });

  it('au retour, relit l’état chez le prestataire et montre le détail d’un versement', async () => {
    const appels = fauxServeur({
      ...communs('ARTISAN'),
      [`POST ${COMPTE}/actualisation`]: compte('ACTIF'),
      [VERSEMENTS]: [200, pageDe(versement('EFFECTUE'))],
    });
    ouvrirSite('/artisan/versements?retour=1');
    expect(await screen.findByText(t.etats.ACTIF)).toBeTruthy();
    expect(appels.some((a) => a.methode === 'GET' && a.chemin === COMPTE)).toBe(false);
    expect(screen.queryByRole('button', { name: t.activer })).toBeNull();
    expect(await screen.findByText(/108,00/)).toBeTruthy();
    expect(screen.getByText(/12,00/)).toBeTruthy();
    const lien = screen.getByRole('link', { name: tp.mission(4) });
    expect(lien.getAttribute('href')).toBe('/artisan/missions/4');
  });

  it('lien expiré : l’artisan peut reprendre son inscription', async () => {
    fauxServeur({
      ...communs('ARTISAN'),
      [`GET ${COMPTE}`]: compte('EN_ATTENTE'),
      [VERSEMENTS]: [200, pageDe()],
    });
    ouvrirSite('/artisan/versements?rafraichir=1');
    expect(await screen.findByText(t.lienExpire)).toBeTruthy();
    expect(await screen.findByRole('button', { name: t.continuer })).toBeTruthy();
  });

  it('paiement en ligne désactivé : aucune inscription proposée', async () => {
    fauxServeur({
      ...communs('ARTISAN'),
      [`GET ${COMPTE}`]: compte(null, false),
      [VERSEMENTS]: [200, pageDe()],
    });
    ouvrirSite('/artisan/versements');
    expect(await screen.findByText(t.inactif)).toBeTruthy();
    expect(screen.queryByRole('button', { name: t.activer })).toBeNull();
  });
});

describe('versement vu depuis la mission', () => {
  const mission = {
    id: 4,
    statut: 'TERMINEE',
    prixFinalCentimes: 12000,
    ville: 'Lyon',
    datePlanifiee: date,
    dateDebut: date,
    dateFin: date,
    creeLe: date,
  };
  const suivi = {
    enLigne: true,
    versement: 'EN_ATTENTE_COMPTE',
    compteArtisanActif: false,
    paiement: {
      missionId: 4,
      statut: 'LIBERE',
      montantCentimes: 12000,
      litige: false,
      creeLe: date,
      payeLe: date,
      clotureLe: date,
    },
  };

  it('le client sait que l’argent attend l’activation de l’artisan', async () => {
    const racine = 'GET /api/clients/moi/missions/4';
    fauxServeur({
      ...communs('CLIENT'),
      [racine]: [
        200,
        {
          mission,
          titreDemande: 'Fuite',
          adresse: null,
          artisanNomAffichage: 'Plomberie Haute',
          artisanTelephone: null,
        },
      ],
      [`${racine}/messages?page=0`]: [200, pageDe()],
      [`${racine}/avis`]: [200, { avis: null }],
      [`${racine}/paiement`]: [200, suivi],
    });
    ouvrirSite('/missions/4');
    expect(await screen.findByText(tp.versementClient.EN_ATTENTE_COMPTE)).toBeTruthy();
    expect(screen.queryByRole('link', { name: tp.activerCompte })).toBeNull();
  });

  it('l’artisan est guidé vers l’activation de son compte', async () => {
    const racine = 'GET /api/artisans/moi/missions/4';
    fauxServeur({
      ...communs('ARTISAN'),
      [racine]: [
        200,
        {
          mission,
          titreDemande: 'Fuite',
          adresse: null,
          clientPrenom: null,
          clientTelephone: null,
        },
      ],
      [`${racine}/messages?page=0`]: [200, pageDe()],
      [`${racine}/paiement`]: [200, suivi],
    });
    ouvrirSite('/artisan/missions/4');
    const lien = await screen.findByRole('link', { name: tp.activerCompte });
    expect(lien.getAttribute('href')).toBe('/artisan/versements');
  });
});

describe('versements en administration', () => {
  const admin = (statut: string) => ({
    ...versement(statut),
    id: 8,
    paiementId: 9,
    profilArtisanId: 3,
    transfertExterne: statut === 'EFFECTUE' ? 'tr_test_1' : null,
    tentatives: 2,
    derniereErreur: statut === 'A_RELANCER' ? 'PrestataireIndisponibleException' : null,
    tenteLe: date,
  });
  const LISTE = 'GET /api/admin/versements?page=0';

  it('relance un versement en échec', async () => {
    fauxServeur({
      ...communs('ADMIN'),
      [LISTE]: [200, pageDe(admin('A_RELANCER'))],
      'POST /api/admin/versements/8/relance': [200, admin('EFFECTUE')],
    });
    ouvrirSite('/admin/versements');
    expect(await screen.findByText('PrestataireIndisponibleException')).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: ta.relancerNom(8) }));
    expect(await screen.findByText(ta.relance(8))).toBeTruthy();
  });

  it('annule un versement fait, après confirmation', async () => {
    fauxServeur({
      ...communs('ADMIN'),
      [LISTE]: [200, pageDe(admin('EFFECTUE'))],
      'POST /api/admin/versements/8/annulation': [200, admin('ANNULE')],
    });
    ouvrirSite('/admin/versements');
    fireEvent.click(await screen.findByRole('button', { name: ta.annulerNom(8) }));
    const fenetre = screen.getByRole('dialog', { name: ta.annulerTitre(8), hidden: true });
    fireEvent.click(within(fenetre).getByRole('button', { name: ta.annuler }));
    expect(await screen.findByText(ta.annule(8))).toBeTruthy();
  });

  it('liste les comptes des artisans', async () => {
    fauxServeur({
      ...communs('ADMIN'),
      'GET /api/admin/comptes-versement?page=0': [
        200,
        pageDe({
          id: 5,
          profilArtisanId: 3,
          compteExterne: 'acct_test_1',
          etat: 'RESTREINT',
          creeLe: date,
          etatLe: date,
        }),
      ],
    });
    ouvrirSite('/admin/comptes-versement');
    const fiche = within(await screen.findByRole('article'));
    expect(fiche.getByText('acct_test_1')).toBeTruthy();
    expect(fiche.getByText(statuts.RESTREINT)).toBeTruthy();
  });
});
